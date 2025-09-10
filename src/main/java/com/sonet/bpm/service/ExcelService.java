package com.sonet.bpm.service;

import com.sonet.bpm.dto.LeaveRequestData;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ExcelService {
  public ByteArrayOutputStream writeOrAppendToExcel(
      List<LeaveRequestData> dataList, InputStream existingExcel) throws Exception {
    Workbook workbook;
    log.info("Bắt đầu xử lý tệp Excel");

    if (existingExcel != null && existingExcel.available() > 0) {
      log.info("Tệp Excel đã tồn tại, đang mở tệp hiện có");
      workbook = new XSSFWorkbook(existingExcel);
    } else {
      log.info("Tệp Excel không tồn tại, tạo mới tệp Excel");
      workbook = new XSSFWorkbook();
    }

    Sheet sheet;
    if (workbook.getNumberOfSheets() > 0) {
      log.info("Tệp Excel đã có sheet, sử dụng sheet đầu tiên");
      sheet = workbook.getSheetAt(0);
      log.info("Tệp Excel đã có sheet, sử dụng sheet đầu tiên");
    } else {
      log.info("Tệp Excel chưa có sheet, tạo mới sheet");
      sheet = workbook.createSheet("Requests");

      // Tạo CellStyle cho wrap text
      CellStyle headerStyle = workbook.createCellStyle();
      headerStyle.setWrapText(true);
      headerStyle.setAlignment(HorizontalAlignment.CENTER);
      headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

      // Tạo header row
      Row header = sheet.createRow(0);
      String[] headers = {
        "STT",
        "Người tạo đơn",
        "Người được tạo",
        "Loại đơn",
        "CBQL duyệt",
        "Phòng",
        "Từ giờ",
        "Từ ngày",
        "Đến giờ",
        "Đến ngày",
        "Tổng số ngày nghỉ",
        "Lý do",
        "Trạng thái cuối",
        "SLA CBQL",
        "SLA HR",
        "Issue key"
      };

      for (int i = 0; i < headers.length; i++) {
        Cell cell = header.createCell(i);
        cell.setCellValue(headers[i]);
        cell.setCellStyle(headerStyle);
        sheet.setColumnWidth(i, 20 * 256);
      }

      log.info("Đã tạo header cho sheet");
    }

    int rowCount = sheet.getPhysicalNumberOfRows();
    log.info("Số lượng dòng hiện tại trong sheet: {}", rowCount);

    CellStyle plainTextStyle = workbook.createCellStyle();
    plainTextStyle.setVerticalAlignment(VerticalAlignment.CENTER);

    int stt = rowCount; // Biến đếm số thứ tự

    // Thêm dữ liệu vào dòng trống tiếp theo
    for (LeaveRequestData data : dataList) {
      DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
      LocalDateTime fromDateTime = LocalDateTime.parse(data.getFromDate(), formatter);
      String fromHour = fromDateTime.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"));
      String fromDate =
          fromDateTime.toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
      LocalDateTime toDateTime = LocalDateTime.parse(data.getToDate(), formatter);
      String toHour = toDateTime.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"));
      String toDate = toDateTime.toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
      Row row = sheet.createRow(rowCount++);

      Cell cellSTT = row.createCell(0);
      cellSTT.setCellValue(stt++);
      cellSTT.setCellStyle(plainTextStyle);

      Cell cell0 = row.createCell(1);
      cell0.setCellValue(data.getEmployeeName());
      cell0.setCellStyle(plainTextStyle);

      Cell cell1 = row.createCell(2);
      cell1.setCellValue(data.getAssignee());
      cell1.setCellStyle(plainTextStyle);

      Cell cell2 = row.createCell(3);
      cell2.setCellValue(data.getRequestType());
      cell2.setCellStyle(plainTextStyle);

      Cell cell3 = row.createCell(4);
      cell3.setCellValue(data.getApprover());
      cell3.setCellStyle(plainTextStyle);

      Cell cell4 = row.createCell(5);
      cell4.setCellValue(data.getOrg());
      cell4.setCellStyle(plainTextStyle);

      Cell cell5 = row.createCell(6);
      cell5.setCellValue(fromHour);
      cell5.setCellStyle(plainTextStyle);

      Cell cell6 = row.createCell(7);
      cell6.setCellValue(fromDate);
      cell6.setCellStyle(plainTextStyle);

      Cell cell7 = row.createCell(8);
      cell7.setCellValue(toHour);
      cell7.setCellStyle(plainTextStyle);

      Cell cell8 = row.createCell(9);
      cell8.setCellValue(toDate);
      cell8.setCellStyle(plainTextStyle);

      Cell cell9 = row.createCell(10);
      cell9.setCellValue(data.getOffdayNumber());
      cell9.setCellStyle(plainTextStyle);

      Cell cell10 = row.createCell(11);
      cell10.setCellValue(data.getReason());
      cell10.setCellStyle(plainTextStyle);

      Cell cell11 = row.createCell(12);
      cell11.setCellValue(data.getStatus());
      cell11.setCellStyle(plainTextStyle);

      Cell cell12 = row.createCell(13);
      cell12.setCellValue(data.getSlaApprover());
      cell12.setCellStyle(plainTextStyle);

      Cell cell13 = row.createCell(14);
      cell13.setCellValue(data.getSlaHr());
      cell13.setCellStyle(plainTextStyle);

      Cell cell14 = row.createCell(15);
      cell14.setCellValue(data.getIssueKey());
      cell14.setCellStyle(plainTextStyle);

      log.info(
          "Đã thêm dữ liệu vào dòng {}: {}, {}, {}, {}",
          rowCount,
          data.getEmployeeName(),
          data.getFromDate(),
          data.getToDate(),
          data.getReason());
    }
    for (int i = 0; i < 16; i++) {
      sheet.setColumnWidth(i, 20 * 256);
    }

    // Ghi tệp Excel ra ByteArrayOutputStream
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    workbook.write(out);
    workbook.close();
    log.info("Tệp Excel đã được ghi thành công vào ByteArrayOutputStream");

    return out;
  }
}
