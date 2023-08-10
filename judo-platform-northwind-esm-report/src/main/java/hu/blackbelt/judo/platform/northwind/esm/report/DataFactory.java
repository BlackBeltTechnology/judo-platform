package hu.blackbelt.judo.platform.northwind.esm.report;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.collect.ImmutableList;

import hu.blackbelt.judo.platform.test.api.northwind.services.categoryinfo.CategoryInfo;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;
import hu.blackbelt.judo.platform.test.api.northwind.services.orderitem.OrderItem;
import hu.blackbelt.judo.platform.test.api.northwind.services.productinfo.ProductInfo;
import hu.blackbelt.judo.platform.test.api.northwind.services.shipperinfo.ShipperInfo;
import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRAbstractBeanDataSourceProvider;

public class DataFactory {
	
	public static InternationalOrderInfo createBean() {
		ShipperInfo shipper = ShipperInfo.builder()
				.withCompanyName("Copmapny")
				.build();
		
		InternationalOrderInfo order1 = InternationalOrderInfo.builder()
			.withShipper(shipper)
			.withCustomsDescription("Description")
			.withDeliveryFrom(LocalTime.now())
			.withDeliveryTo(LocalTime.now())
			.withExciseTax(12.0)
			.withOrderDate(LocalDateTime.now())
			.withItems(createOrderItemCollection())
			.build();
		
		return order1;		
	}

	public static List<InternationalOrderInfo> createInternationalCollection() {
		return ImmutableList.<InternationalOrderInfo>of(
				createBean(), 
				createBean());
	}

	public static List<OrderItem> createOrderItemCollection() {
		CategoryInfo category1 = CategoryInfo.builder()
				.withCategoryName("Category 1")
				.build();

		CategoryInfo category2 = CategoryInfo.builder()
				.withCategoryName("Category 2")
				.build();
		

		ProductInfo product1 = ProductInfo.builder()
				.withCategory(category1)
				.withProductName("Product 1")
				.withUnitPrice(112.0)
				.withWeight(12.0)
				.build();

		ProductInfo product2 = ProductInfo.builder()
				.withCategory(category2)
				.withProductName("Product 2")
				.withUnitPrice(13.0)
				.withWeight(1.0)
				.build();


		return ImmutableList.<OrderItem>of(
				OrderItem.builder()
					.withProduct(product1)
					.withQuantity(23)
					.withDiscount(10.0)
					.withUnitPrice(112.0)
					.build(),
				OrderItem.builder()
					.withProduct(product2)
					.withQuantity(11)
					.withDiscount(0.0)
					.withUnitPrice(13.0)
					.build());
	}

}
