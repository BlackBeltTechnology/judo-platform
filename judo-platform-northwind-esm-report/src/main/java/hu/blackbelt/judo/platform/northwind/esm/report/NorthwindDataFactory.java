package hu.blackbelt.judo.platform.northwind.esm.report;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.collect.ImmutableList;

import hu.blackbelt.judo.platform.northwind.esm.report.utils.PrimitiveFactory;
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

public class NorthwindDataFactory {
	
	public static InternationalOrderInfo createInternationalOrderInfo(int numOfItems) {
		return InternationalOrderInfo.builder()
			.withShipper(createShipperInfo())
			.withCustomsDescription(PrimitiveFactory.word(25))
			.withDeliveryFrom(LocalTime.now())
			.withDeliveryTo(LocalTime.now().plusHours(10))
			.withExciseTax(PrimitiveFactory.doubleValue(0, 10, 2))
			.withOrderDate(LocalDateTime.now())
			.withItems(createOrderItemCollection(PrimitiveFactory.intValue(1, numOfItems)))
			.build();
	}

	public static List<InternationalOrderInfo> createInternationalOrderInfoCollection(int numOfOrder, int numOfItems) {
		List<InternationalOrderInfo> ret = new ArrayList<>();
		for (int i = 0; i<numOfOrder; i++) {
			ret.add(createInternationalOrderInfo(numOfItems));
		}
		return ret;
	}

	public static List<OrderItem> createOrderItemCollection(int numOfItems) {
		List<OrderItem> ret = new ArrayList<>();
		for (int i = 0; i<numOfItems; i++) {
			ret.add(createOrderItem());
		}
		return ret;
	}

	public static OrderItem createOrderItem() {
		return OrderItem.builder()
			.withProduct(createProductInfo())
			.withQuantity(PrimitiveFactory.intValue(1, 100))
			.withDiscount(PrimitiveFactory.doubleValue(1, 20, 0))
			.withUnitPrice(PrimitiveFactory.doubleValue(1, 2000, 2))
			.build();
	}

	public static CategoryInfo createCategoryInfo() {
		return CategoryInfo.builder()
				.withCategoryName(PrimitiveFactory.word().toUpperCase())
				.build();	
	}

	public static ProductInfo createProductInfo() {
		return ProductInfo.builder()
				.withCategory(createCategoryInfo())
				.withProductName(PrimitiveFactory.word(10))
				.withUnitPrice(PrimitiveFactory.doubleValue(1, 2000, 2))
				.withWeight(PrimitiveFactory.doubleValue(1, 30, 0))
				.build();	
	}

	public static ShipperInfo createShipperInfo() {
		return ShipperInfo.builder()
				.withCompanyName(PrimitiveFactory.word(5))
				.build();
	}

}
