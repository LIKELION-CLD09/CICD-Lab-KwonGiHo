# 로컬 완전체 CI/CD 파이프라인 정리

코드를 `main`에 push하면 테스트, 이미지 빌드, GHCR 푸시, 매니페스트 태그 갱신, Argo CD 동기화, Argo Rollouts 롤링 업데이트까지 사람의 개입 없이 이어지는 파이프라인입니다.

## 구성

| 계층 | 도구 | 파일 | 역할 |
| --- | --- | --- | --- |
| PR 검증 | GitHub Actions | `.github/workflows/ci.yml` | PR 시 Gradle 빌드와 JUnit 테스트, HTML 리포트 업로드. 필수 상태 체크로 사용 |
| 통합 CD | GitHub Actions | `.github/workflows/cd-gitops.yml` | `app/**` push 시 테스트, Docker 빌드와 GHCR 푸시, 매니페스트 태그 자동 커밋 |
| 레지스트리 | GHCR | `ghcr.io/likelion-cld09/cicd-lab-kwongiho` | 커밋 SHA 기반 불변 태그(`sha-xxxxxxx`) 보관 |
| GitOps | Argo CD | `deploy/argocd-app.yaml` | `deploy/gitops/`를 감시하고 Auto-Sync, Self-Heal 수행 |
| 배포 | Argo Rollouts | `deploy/gitops/rollout.yaml` | Canary 50%, 15초 대기, 100% 무중단 전환 |

## 흐름

1. `app/` 코드를 수정하고 `main`에 push합니다.
2. `cd-gitops.yml`의 Job 1(JUnit 테스트)이 통과해야 Job 2가 실행됩니다.
3. Job 2가 Multi-stage 이미지를 빌드해 `sha-<7자리>` 태그와 `latest`로 GHCR에 푸시합니다.
4. Job 3이 `deploy/gitops/rollout.yaml`의 이미지 태그를 새 SHA로 바꿔 `[skip ci]` 메시지로 자동 커밋합니다.
5. Argo CD가 변경을 감지해 Rollout을 갱신하고, Argo Rollouts가 새 Pod를 점진적으로 교체합니다.
6. `/api/version` 응답의 `version`과 `message`로 배포 결과를 확인합니다.

## 안전장치

- 자동 커밋 메시지에 `[skip ci]`를 넣고 트리거를 `paths: app/**`로 제한해 무한 루프를 막습니다.
- Job별 `permissions`를 최소화하고 `contents: write`는 매니페스트 갱신 Job에만 줍니다.
- `concurrency`와 `git pull --rebase`로 파이프라인이 겹칠 때의 커밋 충돌을 막습니다.
- 시크릿(`ghcr-secret`, `app-secret`)은 클러스터에만 두고 Git에는 Secret 이름만 선언합니다.

## 실행 이력

| 항목 | 값 |
| --- | --- |
| 트리거 커밋 | `1730e42` feat: VersionController 자동 배포 시연 메시지 업데이트 |
| 워크플로 실행 | Full CI/CD Pipeline #1, 3개 Job 모두 성공, 총 2분 29초 |
| 자동 커밋 | `a502f53` chore(gitops): update my-app image to sha-1730e42 [skip ci] (`github-actions[bot]`) |
| Argo CD | `my-app-gitops` Synced / Healthy, `main(a502f53)` |
| 배포 전 응답 | version `sha-d029e21`, message `Hello from v2 Release!` |
| 배포 후 응답 | version `sha-1730e42`, message `Auto Deployed via GitHub Actions + GHCR + Argo CD!` |

## 운영 메모

- main 보호 규칙(PR 필수)이 켜져 있으면 봇의 직접 push가 `GH006`으로 막힙니다. 이번 시연에서는 규칙을 일시적으로 비활성화했다가 다시 켰습니다.
- 실무에서는 앱 저장소와 GitOps 매니페스트 저장소를 분리해, 앱 저장소의 PR 보호는 유지하고 매니페스트 저장소에만 봇 push를 허용합니다.
