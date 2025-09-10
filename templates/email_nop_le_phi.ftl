<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8">
  <style>
    body { font-family: Arial, sans-serif; line-height: 1.6; }
    .container { max-width: 700px; margin: auto; padding: 20px; }
    .header { font-size: 18px; font-weight: bold; color: #2e7d32; }
    .content { margin-top: 10px; }
    .footer { margin-top: 30px; font-size: 13px; color: #777; }
  </style>
</head>
<body>
  <div class="container">
    <div class="content">
      <p>Hồ sơ Cấp Giấy chứng nhận tên định danh <strong>${ten_dinh_danh}</strong> của <strong>${ten_don_vi}</strong> đã được phê duyệt!</p>

      <p>Để hoàn thành quy trình Cấp giấy chứng nhận tên định danh, đề nghị bạn thực hiện nộp Lệ phí theo quy định như sau:</p>

      <p><strong>I. Thông tin về Lệ phí phải nộp</strong></p>
      <ul>
        <li>Tên loại Lệ phí: Lệ phí cấp/cấp lại/gia hạn Giấy chứng nhận tên định danh.</li>
        <li>Mức thu chi tiết: 200.000 đ/lần cấp lần đầu; 100.000 đ/lần cấp lại/sửa đổi</li>
        <li>${ten_don_vi} được Cấp Giấy chứng nhận tên định danh: <strong>${ten_dinh_danh}</strong></li>
        <li>Tổng số tiền Lệ phí mà đơn vị phải nộp là: <strong>${total_fee} đồng</strong></li>
      </ul>

      <p><strong>II. Phương thức nộp Lệ phí</strong></p>
      <ul>
        <li>Nộp qua tài khoản:</li>
        <ul>
          <li>Tên tài khoản: Cục An ninh mạng và phòng, chống tội phạm sử dụng công nghệ cao.</li>
          <li>Số tài khoản: 1135819999 tại Ngân hàng TMCP Ngoại thương Việt Nam (Vietcombank), Sở giao dịch.</li>
        </ul>
        <li>Nội dung nộp: “Nộp lệ phí Cấp cho tên định danh <strong>${ten_dinh_danh}</strong>”.</li>
        <li>Mọi thắc mắc xin liên hệ thư điện tử: tendinhdanh@vncert.vn.</li>
      </ul>

      <p><strong>III. Thông tin người nộp lệ phí:</strong></p>
      <ul>
        <li>Họ tên: <strong></strong> (Tên công ty hoặc cá nhân đối với Hộ kinh doanh)</li>
        <li>Địa chỉ: <strong></strong>(Ghi trên Giấy biên nhận)</li>
        <li>Mã số thuế: <strong></strong></li>
      </ul>

      <p>Trân trọng,<br/>
      <strong>Cục An ninh mạng và phòng, chống tội phạm sử dụng công nghệ cao</strong></p>
    </div>

    <div class="footer">
      (*) PS: Sau khi nộp lệ phí, bạn thông báo lại qua email này thông tin và hình ảnh chứng minh việc nộp lệ phí.
    </div>
  </div>
</body>
</html>
