package com.app.entity;

import java.io.Serializable;
import java.util.Date;
import java.util.List;



import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@ToString(exclude = "authorities")
@Entity
@Table(name = "Accounts")
public class Account  implements Serializable{
    @Id
    String username;
    String password;
    String fullname;
    String email;
    String sdt;
    String address;
    @Temporal(TemporalType.DATE)
    Date createDate = new Date();
    @JsonIgnore
    @OneToMany(mappedBy = "account")
    List<Order> orders;

    @JsonIgnore
    @OneToMany(mappedBy = "account", fetch = FetchType.EAGER)
    List<Authority> authorities;

    @Column(name = "is_vip")
    Boolean vip = false;
    @Temporal(TemporalType.DATE)
    @Column(name = "vip_since")
    Date vipSince;
    @Transient
    String confirmPassword;
}
