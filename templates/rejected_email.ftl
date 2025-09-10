<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8">
  <style>
    body { font-family: Arial, sans-serif; line-height: 1.6; }
    .container { max-width: 700px; margin: auto; padding: 20px; }
    .header { font-size: 18px; font-weight: bold; color: #d32f2f; }
    .content { margin-top: 10px; }
    .footer { margin-top: 30px; font-size: 13px; color: #777; }
  </style>
</head>
<body>
  <div class="container">

    <div class="content">
      <p>Cục An ninh mạng và phòng, chống tội phạm sử dụng công nghệ cao gửi lại kết quả hồ sơ!</p>

      <p>Hồ sơ Cấp Giấy chứng nhận tên định danh <strong>${nameRecord}</strong> của <strong>${organization}</strong> đã bị từ chối!</p>

      <p><strong>Lý do:</strong></p>
      <p><em>${rejectionReason}</em></p>

      <p>Đề nghị quý đơn vị bổ sung, hoàn thiện lại hồ sơ theo đúng quy định để được cấp Giấy chứng nhận tên định danh.</p>

      <p>Trân trọng,<br/>
      <strong>Cục An ninh mạng và phòng, chống tội phạm sử dụng công nghệ cao</strong></p>
    </div>

    <div class="footer">
      (*) Đây là email tự động, vui lòng không phản hồi lại email này.
    </div>
  </div>
</body>
</html>
