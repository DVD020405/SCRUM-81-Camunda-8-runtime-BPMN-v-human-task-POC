# S1-ST-24 — Camunda 8 Human Task POC (Java)
Demo độc lập cho Sprint 1. Java 21, Spring Boot 4.0.10, Maven, Camunda Orchestration REST API v2. Không thay đổi framework, API, database của repository chính; chỉ ghép vào đúng repository sau khi review. Không cần Node.js, PostgreSQL hoặc Job Worker cho demo này.

## 1. Luồng BPMN
Start → Review Sample Exception (Camunda User Task) → End.
User Task không có assignee mặc định để thực hiện Claim. Form có ID ngoại lệ giả lập, ghi chú và checkbox Review Completed. Giao nhiệm vụ không phải quyền phê duyệt nghiệp vụ. Backend chỉ khởi tạo biến giả lập; nhập ghi chú giả lập nếu dùng Tasklist.

## 2. Chuẩn bị Runtime DEV (Windows PowerShell)
Đọc docs/SCRUM-25_Review.md, điền kết quả sau khi mở các ticket thật. Xác nhận cấu hình Compose được nhóm duyệt. Tham chiếu config/DEV-runtime.md và config/runtime-pin.properties; không tạo thêm runtime nếu đã có.
Ví dụ với thư mục runtime trước đây (chỉ dùng nếu đây là DEV được duyệt và đúng tên file):
```powershell
cd C:\Users\vitin\docker-compose-8.8
 docker compose config --images
 docker compose ps
 # Nếu chưa chạy, dùng đúng lệnh compose của repo. Ví dụ mặc định:
 docker compose up -d
 docker compose ps
 curl.exe -u demo http://localhost:8080/v2/topology
```
Nếu dùng `-f`, `--env-file`, `-p` thì giữ nguyên ở mọi lệnh. Kiểm tra gatewayVersion và health; tất cả image cần pin, không latest. Baseline 8.10.10, connectors 8.10.6 (không dùng trong luồng). Chụp E01/E02. Nếu khác, báo reviewer và chỉ đổi pin sau khi được thống nhất. Không lưu mật khẩu trong repo.

## 3. Khởi chạy Java
 IntelliJ: File → Open → chọn thư mục có pom.xml → Load Maven → Project SDK JDK 21. Hoặc PowerShell tại thư mục có pom.xml:
```powershell
java -version
mvn -version
mvn clean test
# Khởi chạy, script hỏi mật khẩu không echo, lưu log Java:
powershell -ExecutionPolicy Bypass -File .\scripts\start-java.ps1
```
Nếu chưa có Maven CLI, cài Maven 3.9.x hoặc dùng Maven tích hợp IntelliJ. Nếu chạy class PocApplication từ IntelliJ, đặt CAMUNDA_USERNAME và CAMUNDA_PASSWORD trong Run Configuration cục bộ, không chia sẻ hoặc commit. CAMUNDA_BASE_URL mặc định http://localhost:8080/v2; POC_PORT mặc định 8091; CAMUNDA_EXPECTED_VERSION mặc định 8.10.10. Dùng tài khoản DEV Basic auth được phép deploy/start/search và task operations. Bản demo không hỗ trợ OIDC/no-auth. Không tắt authorization để chữa lỗi.

Mở http://127.0.0.1:8091/ . Đây là UI demo cục bộ, không có application login, không deploy ra mạng. Ứng dụng giữ credential trong môi trường tiến trình; chỉ dành cho một tester trên máy local.

## 4. Demo chính: Java + Tasklist + Operate
1. Bấm Kiểm tra Runtime. Kiểm tra versionMatches=true; đối chiếu image tag và health. Lưu JSON qua nút Lưu kết quả JSON.
2. Mở src/main/resources/bpmn/human_task_poc.bpmn trong Camunda Modeler để xem sơ đồ. Bấm Deploy BPMN + Form trong UI Java. Lưu E03 gồm response và ảnh BPMN. Java deploy cả hai file trong cùng request.
3. Bấm Start process đúng một lần. Lưu E04 gồm processInstanceKey. Key là chuỗi, không chuyển thành JavaScript Number. Mỗi instance có exceptionId ngẫu nhiên EX-POC-xxxxxxxx.
4. Mở http://localhost:8080/operate, tìm đúng instance key. Chụp E05: ACTIVE, đang chờ tại Review Sample Exception. Nếu chưa thấy, đợi vài giây rồi refresh.
5. Mở http://localhost:8080/tasklist, đăng nhập tài khoản DEV có quyền phù hợp. Tìm task của đúng instance (đối chiếu ID ngoại lệ); chụp E06 chưa nhận. Chọn Claim/Assign to me; chụp E07 assignee.
6. Nhập Review Note: `Synthetic sample reviewed. No business approval.` và tick Review Completed. Complete Task. Chụp E08 thông báo hoặc mục task đã hoàn thành.
7. Operate: tìm lại cùng key, bỏ filter Active nếu cần, chụp E09 Completed và E10 biến reviewCompleted=true. UI Java cũng có nút Xem trạng thái, Tìm User Task, Xem biến. Lưu JSON thực tế. Không coi HTTP 2xx là đủ để kết luận process completed; kiểm tra trạng thái sau.

## 5. Demo phụ: Java thực hiện claim/complete qua API
Tạo instance mới để không trùng bằng chứng. Bấm Tìm User Task; đợi tới khi item xuất hiện. Bấm Xem task (CREATED, chưa gán), Claim với DEV user, Xem task lại đến khi assignee đúng; Complete task; sau đó Xem trạng thái đến COMPLETED. Lưu response trước/sau. Không Complete lặp lại; query có độ trễ. Java dùng identity cấu hình, không chứng minh quyền phê duyệt nghiệp vụ hoặc phân quyền nhiều người.

## 6. API của demo
GET /api/poc/topology; POST /api/poc/deploy; POST /api/poc/instances; GET /api/poc/instances/{key}; GET /api/poc/instances/{key}/tasks; GET /api/poc/instances/{key}/variables; GET /api/poc/tasks/{key}; POST /api/poc/tasks/{key}/claim; POST /api/poc/tasks/{key}/complete.
Các endpoint này chỉ thuộc demo, không sửa OpenAPI nghiệp vụ. Dùng endpoint Camunda v2 tương ứng: /topology, /deployments, /process-instances, /user-tasks/search, /user-tasks/{key}/assignment, /user-tasks/{key}/completion. Các thao tác đọc/ghi có guard cho process ID demo. Guard không thay thế authorization Camunda; không dùng trong production.

## 7. Minh chứng và bàn giao
- evidence/Test_Cases.csv mở bằng Excel. Điền actual result, tester/date/evidence; trạng thái ban đầu Not Run. QA xác nhận theo quy trình nhóm.
- evidence/screenshots/: E01_Runtime_Version, E02_Runtime_Healthy, E03_Deploy, E04_Start, E05_Operate_Before, E06_Unassigned, E07_Claimed, E08_Task_Completed, E09_Operate_After, E10_Variables (.png). Lưu JSON xuất từ UI trong evidence/logs/.
- Log Java nằm tại evidence/logs/java-runtime.log. Có thể lấy `docker compose logs --no-color orchestration` trong đúng thư mục/compose project và lưu riêng sau khi kiểm tra không có dữ liệu nhạy cảm. Không commit raw log nếu chưa được duyệt; .gitignore bỏ qua log và screenshot, đưa bản đã làm sạch vào PR theo chính sách nhóm (force-add chỉ file được duyệt).
- docs/POC_Report.md: điền AC, blocker, giới hạn, PR, reviewer, CI, QA. Không tự tuyên bố PASS/G1/CAT/nghiệm thu.
- CI mẫu .github/workflows/poc-ci.yml chạy Maven verify; nếu tích hợp vào repo chính, điều chỉnh path theo vị trí đã duyệt, không ghi đè CI hiện có.

## 8. Lỗi thường gặp
401: kiểm tra Basic auth. 403: xin đúng quyền DEV, không tự cấp Admin. 404 / empty search: kiểm tra key, quyền và chờ exporter; chắc chắn đang đúng runtime. 409: đã gán/đã hoàn thành hoặc version không đúng. 503: runtime chưa healthy hoặc sai cổng. Port 8091 bận: `$env:POC_PORT='8092'` rồi chạy lại. Nếu deploy trả 400, đọc detail, kiểm tra BPMN/form và version. Không tự đổi cấu hình nghiệp vụ để vượt lỗi.

## 9. Trạng thái bàn giao
Source mẫu, BPMN, form, cấu hình ứng dụng, tham chiếu pin, test mẫu và tài liệu đã tạo. Chưa chạy Maven hoặc deploy vào Camunda tại môi trường tạo file; mọi kết quả runtime là kỳ vọng, không phải evidence thật. SCRUM/RFP chính thức chưa xác thực. Demo chỉ hỗ trợ DEV Basic auth.

Tài liệu chính thức:
- https://docs.camunda.io/docs/apis-tools/orchestration-cluster-api-rest/orchestration-cluster-api-rest-overview/
- https://docs.camunda.io/docs/apis-tools/orchestration-cluster-api-rest/specifications/create-deployment/
- https://docs.camunda.io/docs/apis-tools/frontend-development/task-applications/user-task-lifecycle/
- https://docs.camunda.io/docs/components/modeler/bpmn/user-tasks/
# SCRUM-81-Camunda-8-runtime-BPMN-v-human-task-POC
