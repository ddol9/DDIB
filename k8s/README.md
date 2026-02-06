# Kubernetes Configuration

## 개요
마이크로서비스 아키텍처 배포를 위한 쿠버네티스(k8s) 매니페스트 파일 모음입니다. 배포(Deployment), 서비스(Service), 인그레스(Ingress) 설정 등을 포함합니다.

## 구조
- `auth/`: Auth Service 배포 설정
- `payment/`: Payment Service 배포 설정
- `queue/`: Queue Service 배포 설정
- `realtime/`: RealTime Service 배포 설정
- `reservation/`: Reservation Service 배포 설정
- `swap/`: Swap Service 배포 설정
- `ticketing/`: Ticketing Service 배포 설정
- `gateway/`: API Gateway 배포 설정
- `frontend/`: Frontend 배포 설정
- `ingress/`: Ingress 컨트롤러 설정

## 사용법
`kubectl`을 사용하여 설정을 적용합니다.

```bash
kubectl apply -f .
```