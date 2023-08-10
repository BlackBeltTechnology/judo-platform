package hu.blackbelt.judo.platform.northwind.esm.report;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRDataSourceProvider;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;
import net.sf.jasperreports.engine.JasperReport;

public class OrderItemDataSourceProvider implements JRDataSourceProvider {

	@Override
	public JRDataSource create(JasperReport report) throws JRException {
		return new OrderItemDataSource(DataFactory.createOrderItemCollection(100));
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

/*    
    hu.blackbelt.judo.platform.test.api.northwind.services.productinfo.ProductInfo getProduct();
    java.lang.Double getUnitPrice();
    java.lang.Integer getQuantity();
    java.lang.Double getDiscount();
    java.util.Optional<java.lang.String> getProductName();
    java.util.Optional<java.lang.String> getCategoryName();
    java.util.Optional<java.lang.Double> getPrice();
 */

