package hu.blackbelt.judo.platform.northwind.esm.report;

import java.sql.Timestamp;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRDataSourceProvider;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;
import net.sf.jasperreports.engine.JasperReport;

public class InternationalOrderInfoDataSourceProvider implements JRDataSourceProvider {

	@Override
	public JRDataSource create(JasperReport report) throws JRException {
		return new InternationalOrderInfoDataSource(DataFactory.createInternationalOrderInfoCollection(10, 40));
	}

	@Override
	public void dispose(JRDataSource dataSource) throws JRException {		
	}

	@Override
	public JRField[] getFields(JasperReport report) throws JRException, UnsupportedOperationException {
		JRField customsDescription = new ReportField("customsDescription","", String.class);
		JRField exciseTax = new ReportField("exciseTax","", Double.class);
		JRField orderDate = new ReportField("orderDate","", Timestamp.class);
		JRField shipped = new ReportField("shipped","", Boolean.class);
		JRField hasHeavyItem = new ReportField("getHasHeavyItem","", Boolean.class);
		JRField numberOfItems = new ReportField("numberOfItems","", Integer.class);
		JRField numberOfDiscountedItemsOutOfStock = new ReportField("numberOfDiscountedItemsOutOfStock","", Integer.class);
		JRField numberOfCategories = new ReportField("numberOfCategories","", Integer.class);
		JRField totalPrice = new ReportField("totalPrice","", Double.class);
		JRField totalWeight = new ReportField("totalWeight","", Double.class);

		return new JRField[]{customsDescription, exciseTax, orderDate, shipped, hasHeavyItem, 
				numberOfItems, numberOfDiscountedItemsOutOfStock, numberOfCategories, totalPrice, totalWeight};
	}

	@Override
	public boolean supportsGetFieldsOperation() {
		return true;
	}

}

/*
    InternationalOrderInfoIdentifier identifier();
    java.util.List<hu.blackbelt.judo.platform.test.api.demo.services.orderitem.OrderItem> getItems();
    java.util.List<hu.blackbelt.judo.platform.test.api.demo.services.orderitem.OrderItem> getDiscountedItemsOutOfStock();
    java.util.List<hu.blackbelt.judo.platform.test.api.demo.services.categoryinfo.CategoryInfo> getCategories();
    java.lang.String getCustomsDescription();
    java.lang.Double getExciseTax();
    java.time.LocalDateTime getOrderDate();
    java.util.Optional<hu.blackbelt.judo.platform.test.api.demo.types.priority.Priority> getPriority();
    java.util.Optional<java.lang.String> getShipperName();

    java.util.Optional<java.lang.Boolean> getShipped();
    java.util.Optional<java.lang.Object> getShipperLocation();
    java.util.Optional<java.lang.Boolean> getHasHeavyItem();
    java.util.Optional<java.lang.Integer> getNumberOfItems();
    java.util.Optional<java.lang.Integer> getNumberOfDiscountedItemsOutOfStock();

    java.util.Optional<java.lang.Integer> getNumberOfCategories();
    java.util.Optional<java.lang.Double> getTotalPrice();
    java.util.Optional<java.lang.Double> getTotalWeight();
 */

