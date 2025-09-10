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
        Hồ sơ đăng ký tên định danh <strong>${tenDinhDanh}</strong>
        của <strong>${tenDonVi}</strong> được phê duyệt đã đến hạn trả GCN.
      </p>
    <p>
      Cán bộ xử lý vui lòng gửi GCN đến cá nhân/đơn vị sở hữu tên định danh trước khi quá hạn.
    </p>
    </div>

    <!-- Footer -->
    <div class="footer">
      (*) Đây là email tự động, vui lòng không phản hồi lại email này.
    </div>
  </div>
</body>
</html>
