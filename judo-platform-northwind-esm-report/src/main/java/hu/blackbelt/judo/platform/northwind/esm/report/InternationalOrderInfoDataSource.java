package hu.blackbelt.judo.platform.northwind.esm.report;

import java.util.Collection;

import com.google.common.collect.ImmutableList;

import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;
import net.sf.jasperreports.engine.JRDataSource;

public class InternationalOrderInfoDataSource extends AbstractDataSource<InternationalOrderInfo> {

	public InternationalOrderInfoDataSource() {
		beans = DataFactory.createInternationalCollection();	
	}

	public InternationalOrderInfoDataSource(InternationalOrderInfo param) {
		beans = ImmutableList.<InternationalOrderInfo>of(param);		
	}

	public InternationalOrderInfoDataSource(Collection<InternationalOrderInfo> params) {
		beans = ImmutableList.<InternationalOrderInfo>copyOf(params);		
	}

    public static JRDataSource getDataSource(){
        return new InternationalOrderInfoDataSource();
    }
}
