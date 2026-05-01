package com.finscape.configurator.service;

import java.io.IOException;
import java.sql.Timestamp;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.finscape.commonlib.model.BillerReceiptEntity;


public class BillerReportExporter {
	private XSSFWorkbook workbook;
	private XSSFSheet sheet;
	private Iterable<BillerReceiptEntity> listBiller;

	public BillerReportExporter(Iterable<BillerReceiptEntity> listBillerReceipt) {
		this.listBiller = listBillerReceipt;
		workbook = new XSSFWorkbook();
	}

	private void writeHeaderLine() {
		sheet = workbook.createSheet("reportReport");
		Row row = sheet.createRow(0);
		CellStyle style = workbook.createCellStyle();
		XSSFFont font = workbook.createFont();
		font.setBold(true);
		font.setFontHeight(16);
		style.setFont(font);

		createCell(row, 0, "Receipt Id", style);
		createCell(row, 1, "Biller Name", style);
		createCell(row, 2, "Ac Entry Sr No", style);
		createCell(row, 3, "Ac Noe", style);
		createCell(row, 4, "Trn Dt", style);
		createCell(row, 5, "Amount", style);
		createCell(row, 6, "Description", style);
		createCell(row, 7, "Student No", style);
		createCell(row, 8, "Student Name", style);
		createCell(row, 9, "Notification Stts", style);
		createCell(row, 10, "Notification Date", style);
		createCell(row, 11, "Receipt Details", style);
		createCell(row, 12, "Retry Count", style);
		createCell(row, 13, "Destination Request", style);
		createCell(row, 14, "Destination Response", style);

	}

	private void createCell(Row row, int columnCount, Object value, CellStyle style) {
		sheet.autoSizeColumn(columnCount);
		Cell cell = row.createCell(columnCount);
		if (value instanceof Integer) {
			cell.setCellValue((Integer) value);
		} else if (value instanceof Boolean) {
			cell.setCellValue((Boolean) value);
		} else if (value instanceof Long) {
			cell.setCellValue((Long) value);
		} else if (value instanceof Timestamp) {
			cell.setCellValue((Timestamp) value);
		} else {
			cell.setCellValue((String) value);
		}
		cell.setCellStyle(style);
	}

	private void writeDataLines() {
		int rowCount = 1;

		CellStyle style = workbook.createCellStyle();
		XSSFFont font = workbook.createFont();
		font.setFontHeight(14);
		style.setFont(font);

		for (BillerReceiptEntity biller : listBiller) {
			Row row = sheet.createRow(rowCount++);
			int columnCount = 0;

			createCell(row, columnCount++, biller.getReceiptId(), style);
			createCell(row, columnCount++, biller.getBillerName(), style);
			createCell(row, columnCount++, biller.getAcEntrySrNo(), style);
			createCell(row, columnCount++, biller.getAcNo(), style);
			createCell(row, columnCount++, biller.getTrnDt(), style);
			createCell(row, columnCount++, biller.getAmount(), style);
			createCell(row, columnCount++, biller.getDescription(), style);
			createCell(row, columnCount++, biller.getStudentNo(), style);
			createCell(row, columnCount++, biller.getStudentName(), style);
			createCell(row, columnCount++, biller.getNotificationStts(), style);
			createCell(row, columnCount++, biller.getNotificationDate(), style);
			createCell(row, columnCount++, biller.getReceiptDetails(), style);
			createCell(row, columnCount++, biller.getRetryCount(), style);
			createCell(row, columnCount++, biller.getDestinationRequest(), style);
			createCell(row, columnCount++, biller.getDestinationResponse(), style);

		}
	}

	public void export(HttpServletResponse response) throws IOException {
		writeHeaderLine();
		writeDataLines();

		ServletOutputStream outputStream = response.getOutputStream();
		workbook.write(outputStream);
		workbook.close();

		outputStream.close();

	}
}
