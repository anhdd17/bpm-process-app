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
    <div class="header">[THÔNG BÁO] Từ chối hồ sơ đăng ký tên định danh</div>

    <div class="content">
      <p>Kính gửi <strong>${organization}</strong>,</p>

      <p>Chúng tôi đã nhận được hồ sơ đăng ký tên định danh <strong>${brandName}</strong> của quý đơn vị, được nộp vào lúc <strong>${submittedAt}</strong>.</p>

      <p>Sau khi xem xét, chúng tôi rất tiếc phải thông báo rằng hồ sơ của quý đơn vị <strong>chưa đủ điều kiện để được phê duyệt</strong> vì lý do sau:</p>

      <p><em>${rejectionReason}</em></p>

      <p>Quý đơn vị vui lòng rà soát và hoàn thiện lại hồ sơ theo đúng yêu cầu quy định tại Nghị định 91/2020/NĐ-CP và gửi lại để được xử lý.</p>

      <p>Mọi thắc mắc xin vui lòng liên hệ với bộ phận hỗ trợ để được giải đáp.</p>

      <p>Trân trọng,<br/>
      <strong>Trung tâm Quản lý Tên định danh Quốc gia</strong></p>
    </div>

    <div class="footer">
      (*) Đây là email tự động, vui lòng không phản hồi lại email này.
    </div>
  </div>
</body>
</html>
