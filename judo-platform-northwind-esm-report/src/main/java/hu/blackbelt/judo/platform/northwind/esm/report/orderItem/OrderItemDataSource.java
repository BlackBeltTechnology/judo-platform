package hu.blackbelt.judo.platform.northwind.esm.report.orderItem;

import java.util.Collection;

import com.google.common.collect.ImmutableList;

import hu.blackbelt.judo.platform.northwind.esm.report.utils.AbstractDataSource;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;
import hu.blackbelt.judo.platform.test.api.northwind.services.orderitem.OrderItem;
import net.sf.jasperreports.engine.JRDataSource;

public class OrderItemDataSource extends AbstractDataSource<OrderItem> {

	public OrderItemDataSource(OrderItem param) {
		beans = ImmutableList.<OrderItem>of(param);		
	}

	public OrderItemDataSource(Collection<OrderItem> params) {
		beans = ImmutableList.<OrderItem>copyOf(params);		
	}

	public OrderItemDataSource(InternationalOrderInfo param) {
		beans = param.getItems();
	}
	
}
