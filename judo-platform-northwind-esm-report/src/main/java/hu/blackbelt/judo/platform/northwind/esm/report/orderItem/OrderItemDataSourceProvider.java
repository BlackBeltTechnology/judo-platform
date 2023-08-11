package hu.blackbelt.judo.platform.northwind.esm.report.orderItem;

import hu.blackbelt.judo.platform.northwind.esm.report.NorthwindDataFactory;
import hu.blackbelt.judo.platform.northwind.esm.report.utils.ReportField;
import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRDataSourceProvider;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;
import net.sf.jasperreports.engine.JasperReport;

public class OrderItemDataSourceProvider implements JRDataSourceProvider {

	@Override
	public JRDataSource create(JasperReport report) throws JRException {
		return new OrderItemDataSource(NorthwindDataFactory.createOrderItemCollection(100));
	}

	@Override
	public void dispose(JRDataSource dataSource) throws JRException {		
	}

	@Override
	public JRField[] getFields(JasperReport report) throws JRException, UnsupportedOperationException {
		JRField unitPrice = new ReportField("unitPrice","", Double.class);
		JRField quantity = new ReportField("quantity","", Integer.class);
		JRField discount = new ReportField("discount","", Integer.class);
		JRField productName = new ReportField("productName","", String.class);
		JRField categoryName = new ReportField("categoryName","", String.class);
		JRField price = new ReportField("price","", Double.class);

		return new JRField[]{unitPrice, quantity, discount, productName, categoryName, price};
	}

	@Override
	public boolean supportsGetFieldsOperation() {
		return true;
	}

}
