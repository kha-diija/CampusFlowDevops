# Terraform : cluster Kind, namespace et Secret
terraform {
  backend "local" {}

  required_providers {
    kind = {
      source  = "tehcyx/kind"
      version = "~> 0.11.0"
    }
    kubernetes = {
      source  = "hashicorp/kubernetes"
      version = "~> 2.0"
    }
  }
}

variable "db_password" {
  type      = string
  sensitive = true
}

variable "jwt_secret" {
  type      = string
  sensitive = true
}

resource "kind_cluster" "campusflow" {
  name            = "campusflow"
  node_image      = "kindest/node:v1.35.0"
  wait_for_ready  = true
  kubeconfig_path = pathexpand("~/.kube/campusflow")

  kind_config {
    kind        = "Cluster"
    api_version = "kind.x-k8s.io/v1alpha4"

    node {
      role = "control-plane"

      # Application
      extra_port_mappings {
        container_port = 30080
        host_port      = 3000
      }
      # SonarQube
      extra_port_mappings {
        container_port = 30000
        host_port      = 9000
      }
      # Grafana
      extra_port_mappings {
        container_port = 30030
        host_port      = 3001
      }
      # Prometheus
      extra_port_mappings {
        container_port = 30090
        host_port      = 9090
      }
    }
  }
}

provider "kubernetes" {
  host                   = kind_cluster.campusflow.endpoint
  client_certificate     = kind_cluster.campusflow.client_certificate
  client_key             = kind_cluster.campusflow.client_key
  cluster_ca_certificate = kind_cluster.campusflow.cluster_ca_certificate
}

resource "kubernetes_namespace_v1" "campusflow" {
  depends_on = [kind_cluster.campusflow]

  metadata {
    name = "campusflow"
  }
}

resource "kubernetes_secret_v1" "campusflow" {
  metadata {
    name      = "campusflow-secret"
    namespace = kubernetes_namespace_v1.campusflow.metadata[0].name
  }

  data = {
    POSTGRES_PASSWORD = var.db_password
    DB_PASSWORD       = var.db_password
    JWT_SECRET        = var.jwt_secret
  }
}
