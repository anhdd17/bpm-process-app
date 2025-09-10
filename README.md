# bpm-process-app
# Hệ thống BPM

**Hệ thống BPM** (Business Process Management) là giải pháp **Java Spring Boot** phục vụ nội bộ **Sonet** nhằm xây dựng, quản lý và tự động hóa các **luồng quy trình nghiệp vụ**.  
Hệ thống được tích hợp với nhiều thành phần như **Camunda Zeebe**, **Kafka**, **PostgreSQL** và **Jira** để tối ưu hóa xử lý và theo dõi tiến trình công việc.

---

## 📌 Mục đích

- Xây dựng và quản lý **các quy trình nghiệp vụ tự động**.
- Tích hợp các hệ thống nội bộ và bên ngoài để đồng bộ dữ liệu và trạng thái công việc.
- Giảm thiểu thao tác thủ công, nâng cao hiệu quả phối hợp giữa các phòng ban.

---

## 📍 Phạm vi

- Áp dụng **nội bộ** trong công ty **Sonet**.
- Sử dụng cho **tất cả các phòng ban** trong Sonet có nhu cầu tự động hóa quy trình.

---

## 👥 Chủ thể sử dụng

- Các **phòng ban** trong Sonet.
- Đội ngũ **R&D** chịu trách nhiệm phát triển, bảo trì và mở rộng.

---

## ⚖️ Bản quyền

- Thuộc sở hữu của **Sonet**.
- Không phân phối, sao chép hoặc sử dụng ngoài phạm vi Sonet nếu không được cho phép.

---

## 🛠 Công nghệ sử dụng

- **Java 17**
- **Spring Boot** – Framework chính
- **Zeebe Client** – Tích hợp **Camunda** cho BPMN workflow
- **Kafka Consumer** – Xử lý thông điệp bất đồng bộ
- **PostgreSQL** – Cơ sở dữ liệu lưu trữ
- **Jira REST API** – Tích hợp quản lý công việc
- **Docker, K8S** – Đóng gói và triển khai