package hu.blackbelt.judo.platform.northwind.esm.report;

import net.sf.jasperreports.engine.base.JRBaseField;

class ReportField extends JRBaseField {
	private static final long serialVersionUID = 1L;

	public ReportField(String name, String description, Class<?> classType) {
		this.name = name;
		this.description = description;
		this.valueClass = classType;
		this.valueClassName = classType.getName();
	}

	public ReportField(String name, String description) {
		this(name, description, String.class);
	}
}