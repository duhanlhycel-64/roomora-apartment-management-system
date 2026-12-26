package com.duhan.ams.model;
import jakarta.persistence.*; import java.math.BigDecimal;
@Entity @Table(name="units")
public class Unit {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(nullable=false,unique=true) private String unitNumber;
  @Column(nullable=false) private BigDecimal monthlyRent;
  @Column(nullable=false) private String status="AVAILABLE";
  public Long getId(){return id;} public String getUnitNumber(){return unitNumber;} public void setUnitNumber(String u){this.unitNumber=u;}
  public BigDecimal getMonthlyRent(){return monthlyRent;} public void setMonthlyRent(BigDecimal r){this.monthlyRent=r;}
  public String getStatus(){return status;} public void setStatus(String s){this.status=s;}
}
