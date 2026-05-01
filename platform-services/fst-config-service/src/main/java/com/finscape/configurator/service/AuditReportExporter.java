package com.finscape.configurator.service;

import java.io.IOException;
import java.sql.Timestamp;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.finscape.commonlib.model.AuditTrail;

public class AuditReportExporter {
	private XSSFWorkbook workbook;
	private XSSFSheet sheet;
	private Iterable<AuditTrail> listUsers;

	public AuditReportExporter(Iterable<AuditTrail> listUsers) {
		this.listUsers = listUsers;
		workbook = new XSSFWorkbook();
	}

	private void writeHeaderLine() {
		sheet = workbook.createSheet("auditReport");
		Row row = sheet.createRow(0);
		CellStyle style = workbook.createCellStyle();
		XSSFFont font = workbook.createFont();
		font.setBold(true);
		font.setFontHeight(10);
		style.setFont(font);
		for (int i = 0; i < 16; i++) {
			Cell cell = row.getCell(i);
			createCell(row, 0, "SI No", style);
			createCell(row, 1, "Service Name", style);
			createCell(row, 2, "Operation Name", style);
			createCell(row, 3, "Operation/TransferType", style);
			createCell(row, 4, "Source Request", style);
			createCell(row, 5, "Source Request Date", style);
			createCell(row, 6, "Source Response", style);
			createCell(row, 7, "Source Response Date", style);
			createCell(row, 8, "Destination Request", style);
			createCell(row, 9, "Destination Request Date", style);
			createCell(row, 10, "Destination Response", style);
			createCell(row, 11, "Destination Response Date", style);
			createCell(row, 12, "Api Id", style);
			createCell(row, 13, "Url", style);
			createCell(row, 14, "Status", style);
			createCell(row, 15, "Status Description", style);
			Cell cells = row.getCell(i);
			if (cell != null) {
				Font cellFont = workbook.createFont();
				cellFont.setBold(true);
				cells.getCellStyle().setFont(cellFont);
			}
		}
	}

	private void createCell(Row row, int columnCount, Object value, CellStyle style) {
		sheet.autoSizeColumn(columnCount);

		Cell cell = row.createCell(columnCount);
		sheet.setColumnWidth(0, 5 * 256);
		int widthUnits = 13 * 256;
		sheet.setColumnWidth(cell.getColumnIndex(), widthUnits);
		cell.setCellStyle(style);
		XSSFFont font = workbook.createFont();
		font.setFontHeightInPoints((short) 10);
		style.setFont(font);
		cell.setCellStyle(style);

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

		for (AuditTrail user : listUsers) {
			Row row = sheet.createRow(rowCount++);
			int columnCount = 0;
			createCell(row, columnCount++, rowCount - (short) 1, style);
			createCell(row, columnCount++, user.getServiceName(), style);
			createCell(row, columnCount++, user.getOperationName(), style);
			createCell(row, columnCount++, user.getOperationName(), style);
			createCell(row, columnCount++, user.getSourceRequest(), style);
			createCell(row, columnCount++, user.getSourceRequestDate(), style);
			createCell(row, columnCount++, user.getSourceResponse(), style);
			createCell(row, columnCount++, user.getSourceResponseDate(), style);
			createCell(row, columnCount++, user.getDestinationRequest(), style);
			createCell(row, columnCount++, user.getDestinationRequestDate(), style);
			createCell(row, columnCount++, user.getDestinationResponse(), style);
			createCell(row, columnCount++, user.getDestinationResponseDate(), style);
			createCell(row, columnCount++, user.getApiId(), style);
			createCell(row, columnCount++, user.getUrl(), style);
			createCell(row, columnCount++, user.getStatus(), style);
			createCell(row, columnCount++, user.getStatusDescription(), style);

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
