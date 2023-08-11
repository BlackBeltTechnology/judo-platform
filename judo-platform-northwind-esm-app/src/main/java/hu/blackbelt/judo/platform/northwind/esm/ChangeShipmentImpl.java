package hu.blackbelt.judo.platform.northwind.esm;

/*-
 * #%L
 * JUDO Services Northwind ESM services
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo.InternationalOrderInfoDataSource;
import hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo.InternationalOrderInfoReport;
import hu.blackbelt.judo.platform.northwind.esm.report.utils.ReportUtil;
import hu.blackbelt.judo.platform.test.api.northwind._default_transferobjecttypes.entities.order.Order;
import hu.blackbelt.judo.platform.test.api.northwind.authinternalap.AuthInternalAP;
import hu.blackbelt.judo.platform.test.api.northwind.authinternalap.AuthInternalAPDao;
import hu.blackbelt.judo.platform.test.api.northwind.authinternalap.AuthInternalAPIdentifier;
import hu.blackbelt.judo.platform.test.api.northwind.services.alreadyshipped.AlreadyShipped;
import hu.blackbelt.judo.platform.test.api.northwind.services.alreadyshipped.AlreadyShippedException;
import hu.blackbelt.judo.platform.test.api.northwind.services.integerqueryparameter.IntegerQueryParameter;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfoDao;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfoIdentifier;
import hu.blackbelt.judo.platform.test.api.northwind.services.orderinfo.OrderInfo;
import hu.blackbelt.judo.platform.test.api.northwind.services.productinfo.ProductInfo;
import hu.blackbelt.judo.platform.test.api.northwind.services.shipmentchange.ShipmentChange;
import hu.blackbelt.judo.platform.test.api.northwind.services.stats.StatsDao;
import hu.blackbelt.judo.platform.test.api.northwind.services.timestampqueryparameter.TimestampQueryParameter;
import hu.blackbelt.judo.platform.test.api.northwind.services.weightqueryparameter.WeightQueryParameter;
import hu.blackbelt.judo.sdk.query.TimeFilter;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.engine.util.JRSaver;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimplePdfExporterConfiguration;
import net.sf.jasperreports.export.SimplePdfReportConfiguration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.BiFunction;

import static hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfoAttribute.TOTAL_PRICE;
import static hu.blackbelt.judo.platform.test.api.northwind.services.productinfo.ProductInfoAttribute.WEIGHT;
import static hu.blackbelt.judo.sdk.query.NumberFilter.greaterThan;
import static hu.blackbelt.judo.sdk.query.StringFilter.ilike;

@Component(immediate = true, service = {
        hu.blackbelt.judo.platform.test.operation.northwind._default_transferobjecttypes.entities.order.ChangeShipment.class
})
@Slf4j
public class ChangeShipmentImpl implements
        hu.blackbelt.judo.platform.test.operation.northwind._default_transferobjecttypes.entities.order.ChangeShipment
{

    @Reference
    AuthInternalAPDao authInternalAPDao;

    @Reference
    InternationalOrderInfoDao internationalOrderInfoDao;

    @Reference
    StatsDao statsDao;

    private static final BiFunction<AuthInternalAPDao, AuthInternalAPIdentifier, List<InternationalOrderInfo>> SEARCH1 = (dao, id) ->
            dao.queryInternationalOrdersFrom(id, TimestampQueryParameter.builder()
                            .withTimestamp(LocalDateTime.now().minus(5, ChronoUnit.YEARS))
                            .build())
            .filterByTotalPrice(greaterThan(1))
            .orderByDescending(TOTAL_PRICE)
            .execute();

    private static final BiFunction<InternationalOrderInfoDao, InternationalOrderInfoIdentifier, List<ProductInfo>> SEARCH2 = (dao, id) ->
            dao.queryHeavyProducts(id, WeightQueryParameter.builder()
                            .withWeight(0.01)
                            .build())
            .filterByProductName(ilike("%sandisk%"))
            .orderBy(WEIGHT)
            .execute();

    @Activate
    public void activate() {
        try {
            InputStream internationalOrderInfoStream = InternationalOrderInfoDataSource.class.getResourceAsStream("/report/InternationalOrderInfo.jrxml");
            JasperReport jasperReport = JasperCompileManager.compileReport(internationalOrderInfoStream);
            JRSaver.saveObject(jasperReport, "InternationalOrderInfo.jasper");
            InputStream orderItemStream = getClass().getResourceAsStream("/report/OrderItem.jrxml");
            JRSaver.saveObject(JasperCompileManager.compileReport(orderItemStream), "OrderItem.jasper");
        } catch (JRException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public OrderInfo apply(Order _this, ShipmentChange input) throws AlreadyShippedException {

        // TODO: For access generates shorthand for API
        final AuthInternalAP authInternalAP = authInternalAPDao.query()
                .execute(1).get(0);

        final List<InternationalOrderInfo> internationalOrderInfoList =
                authInternalAPDao.queryInternationalOrdersFrom(authInternalAP, TimestampQueryParameter.builder()
                                .withTimestamp(LocalDateTime.now().minus(5, ChronoUnit.YEARS))
                                .build())
                        .filterByTotalPrice(greaterThan(1))
                        .orderByDescending(TOTAL_PRICE)
                        .execute();

        log.info("International orders with price > 5 of last year: {}", internationalOrderInfoList);

        final InternationalOrderInfo internationalOrderInfo = internationalOrderInfoDao.query()
                .execute(1).get(0);

        final List<ProductInfo> productInfoList = internationalOrderInfoDao.queryHeavyProducts(internationalOrderInfo,
                        WeightQueryParameter.builder()
                            .withWeight(0.01)
                            .build())
                    .filterByProductName(ilike("%sandisk%"))
                    .orderBy(WEIGHT)
                    .execute();
        log.info("Sandisk products > 10 g: {}", productInfoList);


        final Boolean hasMoreProductsThan2 = internationalOrderInfoDao
                .queryHasMoreProductsThan(internationalOrderInfo.identifier(), IntegerQueryParameter.builder()
                .withValue(2)
                .build()).get();
        log.info("Has more products than 2: {}", hasMoreProductsThan2);


        List<InternationalOrderInfo> deliveryResult = internationalOrderInfoDao.query()
                .filterByDeliveryTo(TimeFilter.greaterThan(LocalTime.now())).execute();

        if (deliveryResult.size() > 0) {
            log.info("Delivery from: {}", deliveryResult.get(0).getDeliveryFrom());
            log.info("Delivery to: {}", deliveryResult.get(0).getDeliveryTo());
        }

        final Optional<Integer> numberOfOrdersWithDiscountMoreThan50 = statsDao.queryNumberOfOrdersWithDiscount(IntegerQueryParameter.builder()
                .withValue(50)
                .build());
        log.info("Number of orders having discount > 50: {}", numberOfOrdersWithDiscountMoreThan50.orElse(-1));

        generateReport(internationalOrderInfoList);

        throw new AlreadyShippedException("ALREADY_SHIPPED", AlreadyShipped.builder()
                .withMessage("Order is already shipped")
                .build(), new Throwable());
    }

    private void generateReport(Collection<InternationalOrderInfo> orders) {
        orders.stream().forEach(this::generateReport);
    }

    private void generateReport(InternationalOrderInfo order) {
        InternationalOrderInfoDataSource ds = new InternationalOrderInfoDataSource(order);
        InternationalOrderInfoReport.generateInternationalOrderInfo(ReportUtil.OutpuType.PDF, order, new File("internationalOrderInfo-" + order.identifier().getIdentifier().toString() + ".pdf"));
        InternationalOrderInfoReport.generateInternationalOrderInfo(ReportUtil.OutpuType.HTML, order, new File("internationalOrderInfo-" + order.identifier().getIdentifier().toString() + ".html"));
        InternationalOrderInfoReport.generateInternationalOrderInfo(ReportUtil.OutpuType.XLSX, order, new File("internationalOrderInfo-" + order.identifier().getIdentifier().toString() + ".xslx"));
        InternationalOrderInfoReport.generateInternationalOrderInfo(ReportUtil.OutpuType.CSV, order, new File("internationalOrderInfo-" + order.identifier().getIdentifier().toString() + ".csv"));
    }
}
