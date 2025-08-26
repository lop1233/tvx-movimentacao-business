#Valida se snyk executou com sucesso
if [[ "$1" -eq "0" ]] || [[ "$1" -eq "1" ]]; then

    #Transforma resultado do snyk em HTML
    echo "> analysis carried out successfully"
    snyk-to-html -i results_analysis_snyk/$2.json -o results_analysis_snyk/$2.html > /dev/null
    echo "> Vulnerabilities found:"
    pipeline_prod=true
    arg="$6"

    if [ "$arg" = "false" ]; then
        pipeline_prod=false
    fi

    # fim da transformacao do HTML

    # Extrai as contagens de vulnerabilidade criticas,altas,medias e baixas e guardo em variaveis
    count_critical=$(grep -o 'data-snyk-test="critical"' results_analysis_snyk/$2.html | wc -l)
    count_high=$(grep -o 'data-snyk-test="high"' results_analysis_snyk/$2.html | wc -l)
    count_medium=$(grep -o 'data-snyk-test="medium"' results_analysis_snyk/$2.html | wc -l)
    count_low=$(grep -o 'data-snyk-test="low"' results_analysis_snyk/$2.html | wc -l)
    echo -e "\033[1;91m> Critical: $count_critical\033[0m   \033[1;31m > High: $count_high\033[0m   \033[1;33m > Medium: $count_medium\033[0m   \033[1;32m > Low: $count_low\033[0m"
    # Fim da criacao das variaveis

    #Valida se a baseline existe na tabela do dynamo
    check_baseline_exists=$(aws dynamodb get-item --consistent-read --table-name snyk_baseline --key '{"project": {"S": "'"$5"'"}, "type": {"S": "'"$3"'"}}' --query 'Item.project.S' --region $4| jq -r .)
    
    #Se a baseline existe faz a contagem de criticas e altas da tabela e guarda em variaveis
    if [[ "$check_baseline_exists" == "${PROJECT}" ]]; then
        CRITICAL_MAX=$(aws dynamodb get-item --consistent-read --table-name snyk_baseline --key '{"project": {"S": "'"$5"'"}, "type": {"S": "'"$3"'"}}' --query 'Item.critical.N' --region $4| jq -r .)
        HIGH_MAX=$(aws dynamodb get-item --consistent-read --table-name snyk_baseline --key '{"project": {"S": "'"$5"'"}, "type": {"S": "'"$3"'"}}' --query 'Item.high.N' --region $4| jq -r .)
    #Senao a baseline nao exister será criado na tabela dependendo se o projeto for antigo ou um novo projeto
    else
        # Aqui é configurado se o projeto já é existente e não existia no snyk ou se é um novo projeto
        #
        #EXISTING PROJECTS - BASELINE = FIRST ANALYSIS VALUES
        #Se o projeto já for existente ao criar o item adiciona os valores de critical e high retirados da execução
        #creates_dynamo_itens=$(aws dynamodb put-item --table-name snyk_baseline --item '{"project": {"S": "'"$5"'"}, "type": {"S": "'"$3"'"}, "critical": {"N": "'"$count_critical"'"}, "high": {"N": "'"$count_high"'"}}' --region $AWS_REGION_DYNAMO)
        
        #NEW PROJECTS - BASELINE = 0
        #Se o projeto for novo nasce com os valores zerados
        creates_dynamo_itens=$(aws dynamodb put-item --table-name snyk_baseline --item '{"project": {"S": "'"$5"'"}, "type": {"S": "'"$3"'"}, "critical": {"N": "0"}, "high": {"N": "0"}}' --region $AWS_REGION_DYNAMO)
        
        # Pega os valores das tabelas criadas e guarda em variaveis
        CRITICAL_MAX=$(aws dynamodb get-item --consistent-read --table-name snyk_baseline --key '{"project": {"S": "'"$5"'"}, "type": {"S": "'"$3"'"}}' --query 'Item.critical.N' --region $4| jq -r .)
        HIGH_MAX=$(aws dynamodb get-item --consistent-read --table-name snyk_baseline --key '{"project": {"S": "'"$5"'"}, "type": {"S": "'"$3"'"}}' --query 'Item.high.N' --region $4| jq -r .)

        #Diz que novos itens foram criadas na tabela respectiva do projeto
        echo "New itens in DynamoDB for project $5"
    fi
    
    # identifica se criticas/altas esta abaixo ou igual da baseline
    if (( count_critical <= CRITICAL_MAX )) && (( count_high <= HIGH_MAX )); then
        echo -e "\033[42m STATUS: APPROVED    \033[0m"
        echo "$3: APPROVED" >> pipeline-snyk/situation
        if (( count_critical < CRITICAL_MAX )) && ((pipeline_prod)); then
            echo "Updating baseline - Critical"
            aws dynamodb update-item --table-name snyk_baseline --key '{"project": {"S": "'"$5"'"}, "type": {"S": "'"$3"'"}}' --update-expression "SET critical = :newval" --expression-attribute-values '{":newval":{"N":"'"$count_critical"'"}}' --region $AWS_REGION_DYNAMO
        fi
        
        if (( count_high < HIGH_MAX )) && ((pipeline_prod)); then
            echo "Updating baseline - High"
            aws dynamodb update-item --table-name snyk_baseline --key '{"project": {"S": "'"$5"'"}, "type": {"S": "'"$3"'"}}' --update-expression "SET high = :newval" --expression-attribute-values '{":newval":{"N":"'"$count_high"'"}}' --region $AWS_REGION_DYNAMO
        fi
    # Se nao reprova a execucao    
    else
        echo -e "\033[41m  STATUS: DISAPPROVED  \033[0m"
        echo "$3: DISAPPROVED" >> pipeline-snyk/situation
    fi
#Se o snyk nao executou com sucesso falha o processo
else 
    echo -e "\033[41m SNYK ANALYSIS FAILED \033[0m"
    echo "$3: FAILED" >> pipeline-snyk/situation
    echo "Exit code: $1"
fi