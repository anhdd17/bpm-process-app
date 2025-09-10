<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8">
  <style>
    body { font-family: Arial, sans-serif; line-height: 1.6; }
    .container { max-width: 700px; margin: auto; padding: 20px; }
    .header { font-size: 18px; font-weight: bold; color: #d32f2f; }
    .content { margin-top: 10px; color: #000 !important;}
    .footer { margin-top: 30px; font-size: 13px; color: #000 !important; }

    table { border-collapse: collapse; width: 100%; margin-top: 15px; }
    table, th, td { border: 1px solid #ccc; }
    th, td { padding: 8px; text-align: left; }
    th { background-color: #f5f5f5; }
    strong { color: #000 !important; }
  </style>
</head>
<body>
  <div class="container">

    <!-- Nội dung -->
    <div class="content">
      <p>Dear a/c,</p>

      <p>
        Phiếu trình Vv cấp phép Giấy chứng nhận tên định danh ngày <strong>${ngayTrinh}</strong>
        có <strong>${soHoSoTuChoi}</strong> hồ sơ đăng ký tên định danh bị từ chối!
      </p>

      <p>
        <strong>Lý do:</strong><br/>
      </p>

      <p><strong>Danh sách hồ sơ bị từ chối:</strong></p>

      <!-- Bảng danh sách hồ sơ bị từ chối -->
      <table>
        <thead>
          <tr>
            <th>STT</th>
            <th>Số định danh</th>
            <th>Tên định danh</th>
            <th>Tên đơn vị</th>
            <th>Lĩnh vực</th>
          </tr>
        </thead>
        <tbody>
          <#list table_dd as row>
            <tr>
              <td>${row.stt}</td>
              <td>${row.so_dinh_danh}</td>
              <td>${row.ten_dinh_danh}</td>
              <td>${row.ten_don_vi}</td>
              <td>${row.linh_vuc}</td>
            </tr>
          </#list>
        </tbody>


        </tbody>
      </table>

      <p>
        <strong>Đề nghị bạn kiểm tra/đánh giá lại hồ sơ.</strong>
      </p>
    </div>

    <!-- Footer -->
    <div class="footer">
      (*) Đây là email tự động, vui lòng không phản hồi lại email này.
    </div>
  </div>
</body>
</html>
