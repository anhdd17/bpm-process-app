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
    .qrcode { display: block; margin: 20px auto; max-width: 200px; }
    .verify-link { margin-top: 15px; font-size: 14px; }
    .verify-link a { color: #1976d2; text-decoration: none; }
    .verify-link a:hover { text-decoration: underline; }
  </style>
</head>
<body>
  <div class="container">

    <div class="content">
      <p>Cục An ninh mạng và phòng, chống tội phạm sử dụng công nghệ cao gửi bạn Giấy chứng nhận tên định danh.</p>

      <#-- ảnh QR -->
        <p>Mã QR của bạn:</p>
        <img src="cid:qrcodeImage" alt="QR Code" class="qrcode"/>

      <#-- link xác minh -->
      <#if verificationUrl?? && verificationUrl?has_content>
        <div class="verify-link">
          <p>Vui lòng xác nhận tại link dưới đây:</p>
          <p><a href="${verificationUrl}" target="_blank">Xác nhận giấy chứng nhận</a></p>
        </div>
      </#if>

      <p>Đính kèm file GCN đã ký xác nhận.</p>

      <p>Trân trọng,<br/>
      <strong>Cục An ninh mạng và phòng, chống tội phạm sử dụng công nghệ cao</strong></p>
    </div>

        <#if verificationUrl?? && verificationUrl?has_content>
        <div class="verify-link">
          <p>Vui lòng xác nhận tại link dưới đây:</p>
          <p><a href="${verificationUrl}" target="_blank">Xác nhận giấy chứng nhận</a></p>
        </div>
        </#if>
    <div class="footer">
      (*) Đây là email tự động, vui lòng không phản hồi lại email này.
    </div>
  </div>
</body>
</html>
