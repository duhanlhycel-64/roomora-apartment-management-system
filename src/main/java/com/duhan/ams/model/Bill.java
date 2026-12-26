package com.duhan.ams.model;
import jakarta.persistence.*; import java.math.BigDecimal; import java.time.LocalDate;
@Entity @Table(name="bills")
public class Bill {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="lease_id",nullable=false) private Lease lease;
  @Column(nullable=false) private BigDecimal amount;
  @Column(nullable=false) private LocalDate dueDate;
  @Column(nullable=false) private String status="UNPAID";
  public Long getId(){return id;} public Lease getLease(){return lease;} public void setLease(Lease l){this.lease=l;}
  public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal a){this.amount=a;}
  public LocalDate getDueDate(){return dueDate;} public void setDueDate(LocalDate d){this.dueDate=d;}
  public String getStatus(){return status;} public void setStatus(String s){this.status=s;}
}
