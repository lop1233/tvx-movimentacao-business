import requests
import json
import argparse
import os
import re

# Configuração do argparse para capturar o token do GitHub da linha de comando
parser = argparse.ArgumentParser(
    description='Cria e mescla um Pull Request e uma tag no GitHub.')
parser.add_argument('--token', required=True,
                    help='Token de acesso pessoal do GitHub')
args = parser.parse_args()

# Usa o token fornecido como argumento
github_token = args.token
branch_head = os.environ.get('GIT_BRANCH')

# Definição de variáveis
repo_owner = "devconfidence"
repo_name = "tvx-movimentacao-business"
branch_base = "master"

# Headers para autenticação
headers = {
    "Authorization": f"token {github_token}",
    "Accept": "application/vnd.github.v3+json",
}


def extract_tag_name(branch_name):
    re.findall(r'(?:_|-)([\d.]+)$', branch_name)[0]


tag_name = extract_tag_name(branch_head)


def create_pull_request(repo_owner, repo_name, branch_base, branch_head, github_token, title, body):
    url = f"https://api.github.com/repos/{repo_owner}/{repo_name}/pulls"

    pr_data = {
        "title": title,
        "body": body,
        "head": branch_head,
        "base": branch_base
    }

    response = requests.post(url, headers=headers, data=json.dumps(pr_data))

    if response.status_code == 201:
        print("Pull Request criado com sucesso.")
        return response.json()["number"]
    else:
        print(
            f"Falha ao criar o Pull Request. Status code: {response.status_code}")
        # Imprimir a resposta da API para fornecer detalhes sobre a falha
        print("Detalhes do erro:")
        print(response.json())
        return None


def merge_pull_request(repo_owner, repo_name, pull_request_number, github_token):
    url = f"https://api.github.com/repos/{repo_owner}/{repo_name}/pulls/{pull_request_number}/merge"

    merge_data = {
        "commit_title": "Merge do PR",
        "commit_message": "Merge realizado automaticamente."
    }

    response = requests.put(url, headers=headers, data=json.dumps(merge_data))

    if response.status_code == 200:
        print(f"Pull Request #{pull_request_number} mesclado com sucesso.")
    else:
        print(f"Falha ao mesclar o Pull Request #{pull_request_number}.")


def create_tag(repo_owner, repo_name, tag_name, branch_name, github_token):
    api_url = f"https://api.github.com/repos/{repo_owner}/{repo_name}/releases"

    headers = {
        "Authorization": f"Bearer {github_token}",
        "Accept": "application/vnd.github.v3+json"
    }

    data = {
        "tag_name": tag_name,
        "target_commitish": f"{branch_name}",
        "name": f"{tag_name}",
        "body": tag_name,
        "draft": False,
        "prerelease": False
    }

    response = requests.post(api_url, headers=headers, json=data)

    if response.status_code == 201:
        print(f"release {tag_name} created successfully!")
    else:
        print(f"failed to create release. status code: {response.status_code}")
        print(response.text)


# Executando o script
build_number = os.environ.get('BUILD_NUMBER', 'N/A')
pull_request_number = create_pull_request(
    repo_owner, repo_name, branch_base, branch_head, github_token, "pipeline automacao", f"Build number: {build_number}")
if pull_request_number:
    merge_pull_request(repo_owner, repo_name,
                       pull_request_number, github_token)
    create_tag(repo_owner, repo_name, tag_name, branch_base, github_token)
