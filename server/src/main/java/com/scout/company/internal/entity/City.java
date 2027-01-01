package com.scout.company.internal.entity;

import java.math.BigDecimal;
import java.util.UUID;

import com.scout.company.api.Country;
import com.scout.company.api.ImportedCity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cities")
public class City {

	@Id
	@GeneratedValue
	private UUID id;

	private String wikidataId;

	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "country_code")
	private Country country;

	private BigDecimal latitude;

	private BigDecimal longitude;

	protected City() {
	}

	public City(ImportedCity imported) {
		this.wikidataId = imported.wikidataId();
		update(imported);
	}

	public void update(ImportedCity imported) {
		this.name = imported.name();
		this.country = imported.country();
		this.latitude = imported.latitude();
		this.longitude = imported.longitude();
	}

	public UUID getId() {
		return id;
	}

	public String getWikidataId() {
		return wikidataId;
	}

	public String getName() {
		return name;
	}

	public BigDecimal getLatitude() {
		return latitude;
	}

	public BigDecimal getLongitude() {
		return longitude;
	}

}
