package by.bsuir.customs.common.model;

import java.io.Serial;
import java.io.Serializable;

public class Counterparty implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Integer id;
    private String taxId;
    private String name;
    private String countryCode;
    private String address;
    private boolean residentBy;

    public Counterparty() {
    }

    public Counterparty(Integer id, String taxId, String name, String countryCode, String address, boolean residentBy) {
        this.id = id;
        this.taxId = taxId;
        this.name = name;
        this.countryCode = countryCode;
        this.address = address;
        this.residentBy = residentBy;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getTaxId() { return taxId; }
    public void setTaxId(String taxId) { this.taxId = taxId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public boolean isResidentBy() { return residentBy; }
    public void setResidentBy(boolean residentBy) { this.residentBy = residentBy; }

    @Override
    public String toString() {
        return name + " [" + countryCode + ", " + taxId + "]";
    }
}