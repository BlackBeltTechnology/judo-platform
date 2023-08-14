package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import java.util.Collection;

import com.google.common.collect.ImmutableList;

import hu.blackbelt.judo.platform.northwind.esm.report.utils.AbstractDataSource;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;
import net.sf.jasperreports.engine.JRDataSource;

public class InternationalOrderInfoDataSource extends AbstractDataSource<InternationalOrderInfo> {

	public InternationalOrderInfoDataSource(InternationalOrderInfo param) {
		beans = ImmutableList.<InternationalOrderInfo>of(param);		
	}

	public InternationalOrderInfoDataSource(Collection<InternationalOrderInfo> params) {
		beans = ImmutableList.<InternationalOrderInfo>copyOf(params);		
	}
}
