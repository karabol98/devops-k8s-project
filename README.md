# DevOps project: Flask + Redis on Kubernetes

A personal project where I practise the full path from code to a running application: Docker, Kubernetes, Helm, Terraform on AWS and CI/CD with GitHub Actions.

The application is small on purpose. It is a Flask API that counts visits in Redis, so the focus stays on how it is built, tested and deployed.

## How it works

```mermaid
flowchart LR
    PR[Pull request] --> CI[Helm CI on GitHub Actions]
    CI --> Kind[Temporary kind cluster]
    Manual[Manual run] --> CD[Deploy workflow on GitHub Actions]
    CD --> ECR[Amazon ECR]
    CD --> EKS[Amazon EKS]
    TF[Terraform] --> ECR
    TF --> EKS
```

| Part | What it does | Where |
|---|---|---|
| Application | Flask API with `/` (visit counter) and `/health` | `app.py`, `Dockerfile` |
| Helm chart | Installs Flask and Redis, with health probes and resource limits | `charts/devops-app` |
| CI | Builds the image and tests the chart on every pull request | `.github/workflows/helm-ci.yml` |
| Infrastructure | VPC across 2 availability zones, ECR and an EKS cluster with Spot nodes | `terraform` |
| Deploy to AWS | Pushes the image to ECR and applies the manifests to EKS | `.github/workflows/deploy.yml`, `kubernetes` |
| Monitoring | Prometheus and Grafana, installed with the kube-prometheus-stack chart | see below |

## Run it locally

You need Docker, [kind](https://kind.sigs.k8s.io/), kubectl and Helm. This costs nothing.

```bash
docker build -t devops-app:1.0.0 .
kind create cluster --name devops
kind load docker-image devops-app:1.0.0 --name devops
helm upgrade --install demo charts/devops-app --wait
kubectl port-forward svc/demo-devops-app 8080:80
```

Open http://localhost:8080. The `visits` number goes up each time you refresh.

To remove everything:

```bash
kind delete cluster --name devops
```

## What the CI checks

Every pull request runs these steps on a temporary cluster:

1. Lint the Helm chart.
2. Build the Docker image.
3. Create a kind cluster and load the image into it.
4. Install the chart and wait until the pods are ready.
5. Call the application and check that it answers with the visit counter.

## Deploy to AWS

**This creates paid AWS resources.** The cluster is not running all the time: I create it for a demo and destroy it afterwards. The Terraform code uses EKS 1.30, so update `cluster_version` to a supported version first.

```bash
cd terraform
terraform init
terraform plan
terraform apply
```

Then run the **Deploy to EKS** workflow from the Actions tab. It needs the repository secrets `AWS_ACCESS_KEY_ID` and `AWS_SECRET_ACCESS_KEY`. To find the address of the application:

```bash
aws eks update-kubeconfig --name my-devops-cluster --region eu-central-1
kubectl get svc my-devops-service
```

Monitoring:

```bash
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm install monitoring prometheus-community/kube-prometheus-stack
```

When you finish, delete the application first, so that AWS removes its load balancer, and then the infrastructure:

```bash
kubectl delete -f kubernetes/app.yaml
cd terraform
terraform destroy
```

## Screenshots from the AWS deployment

**EKS cluster**

<img width="1399" alt="EKS cluster in the AWS console" src="https://github.com/user-attachments/assets/6994f6ea-35e5-495a-8982-83526d9ed08a" />

**Application behind the load balancer** (first version, before the Redis counter was added)

<img width="902" alt="Application response" src="https://github.com/user-attachments/assets/1f53a1e7-0477-4ecb-8b38-3110055065ae" />

**Grafana dashboards**

<img width="1361" alt="Grafana dashboard" src="https://github.com/user-attachments/assets/87c488c0-d4ec-432d-88b0-4a32b2de131f" />

<img width="1369" alt="Grafana dashboard" src="https://github.com/user-attachments/assets/22b99c4f-02ca-4e23-86e0-06d898b6d483" />

<img width="1369" alt="Grafana dashboard" src="https://github.com/user-attachments/assets/38360f4b-a3cf-4250-b2bd-67d4981698e8" />

## Known limits

- Redis has no persistent volume, so the counter starts again when its pod is replaced.
- The AWS deployment still uses plain manifests. The Helm chart is tested on kind only.
- The deploy workflow uses long-lived AWS keys. Short-lived credentials through OIDC would be safer.

## Next steps

- Add a Java / Spring Boot service that reads the same Redis data (in progress).
- Build a Jenkins pipeline for it.
