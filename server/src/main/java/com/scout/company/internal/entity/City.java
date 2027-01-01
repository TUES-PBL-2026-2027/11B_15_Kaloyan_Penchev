package com.scout.company.internal.entity;

import java.math.BigDecimal;
import java.util.UUID;

import com.scout.company.api.Country;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cities")
public class City {

	@Id
	private UUID id;

	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "country_code")
	private Country country;

	private BigDecimal latitude;

	private BigDecimal longitude;

	/** Used by Hibernate. */
	protected City() {
	}

	public UUID getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public Country getCountry() {
		return country;
	}

	public BigDecimal getLatitude() {
		return latitude;
	}

	public BigDecimal getLongitude() {
		return longitude;
	}

}
