# python branch-manager.py --token $token --branch "release-1.0" --action "lock" | "unlock"

import argparse
import requests

parser = argparse.ArgumentParser(
    description='bloquia ou desbloqueia push para uma branch especifica')
parser.add_argument('--action', required=True, choices=['lock', 'unlock'],
                    help='acao a ser realizada na branch. lock ou unlock')
parser.add_argument('--token', required=True,
                    help='token de acesso a api do github')
parser.add_argument('--branch', required=True,
                    help='qual branch sera feita a acao')
parser.add_argument('--enforce_admins', required=False,
                    choices=["True", "False"],
                    default=False,
                    help='ate mesmo administradores do repositorio nao podem realizar push')
args = parser.parse_args()


def lock(token, owner, repo, branch, enforce_admins):
    """
    Protect a branch on GitHub.

    Args:
    token (str): Personal access token for the GitHub API.
    owner (str): Owner of the repository (username or organization).
    repo (str): Name of the repository.
    branch (str): Name of the branch to protect.
    """

    url = f"https://api.github.com/repos/{owner}/{repo}/branches/{branch}/protection"

    headers = {
        "Authorization": f"token {token}",
        "Accept": "application/vnd.github.v3+json"
    }

    data = {
        "required_status_checks": None,
        "enforce_admins": enforce_admins,
        "required_pull_request_reviews": None,
        "restrictions": None,
        "required_linear_history": False,
        "allow_force_pushes": False,
        "allow_deletions": False,
        "block_creations": False,
        "lock_branch": True  # Lock the branch
    }

    response = requests.put(url, headers=headers, json=data, timeout=10)

    if response.status_code == 200:
        print(f"branch '{branch}' protected successfully.")
    else:
        print("response:", response.json())
        raise f'failed to protect branch. status code: {response.status_code}'


def unlock(token, owner, repo, branch):
    """
    Remove a branch protection on GitHub.

    Args:
    token (str): Personal access token for the GitHub API.
    owner (str): Owner of the repository (username or organization).
    repo (str): Name of the repository.
    branch (str): Name of the branch to remove the protection.
    """

    url = f"https://api.github.com/repos/{owner}/{repo}/branches/{branch}/protection"

    headers = {
        "Authorization": f"token {token}",
        "Accept": "application/vnd.github.v3+json"
    }

    response = requests.delete(url, headers=headers, timeout=10)

    if response.status_code == 204:
        print(f"removed branch protection from '{branch}'.")
    else:
        print("response:", response.json())
        raise f"failed to remove the branch protection. status code: {response.status_code}"


# Exemplo de uso
token = args.token
branch = args.branch
owner = "devconfidence"
repo = "tvx-movimentacao-business"
enforce_admins = args.enforce_admins

if args.action == "lock":
    lock(token, owner, repo, branch, enforce_admins)
elif args.action == "unlock":
    unlock(token, owner, repo, branch)
else:
    raise ValueError(
        'acao nao conhecida. valores possiveis ["lock", "unlock"]')
