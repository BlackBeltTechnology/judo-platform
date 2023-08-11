package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import java.sql.Timestamp;

import hu.blackbelt.judo.platform.northwind.esm.report.NorthwindDataFactory;
import hu.blackbelt.judo.platform.northwind.esm.report.utils.ReportField;
import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRDataSourceProvider;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;
import net.sf.jasperreports.engine.JasperReport;

public class InternationalOrderInfoDataSourceProvider implements JRDataSourceProvider {

	@Override
	public JRDataSource create(JasperReport report) throws JRException {
		return new InternationalOrderInfoDataSource(NorthwindDataFactory.createInternationalOrderInfoCollection(10, 40));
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

