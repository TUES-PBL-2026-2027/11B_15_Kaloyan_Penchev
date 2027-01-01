package com.scout.company.internal.entity;

import java.util.Set;
import java.util.UUID;

import com.scout.company.api.Country;
import com.scout.company.api.Sector;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "companies")
public class Company {

	@Id
	private UUID id;

	private String name;

	private String shortDescription;

	private String websiteUrl;

	private String logoUrl;

	private String linkedinUrl;

	private Short foundedYear;

	@Enumerated(EnumType.STRING)
	@Column(name = "country_code")
	private Country country;

	@ManyToOne(fetch = FetchType.LAZY)
	private City city;

	/** Loaded for up to 100 companies at once, instead of with one query per company. */
	@ElementCollection
	@CollectionTable(name = "company_sectors", joinColumns = @JoinColumn(name = "company_id"))
	@Column(name = "sector")
	@Enumerated(EnumType.STRING)
	@BatchSize(size = 100)
	private Set<Sector> sectors;

	@Column(name = "is_hidden")
	private boolean hidden;

	/** Used by Hibernate. */
	protected Company() {
	}

	public UUID getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getShortDescription() {
		return shortDescription;
	}

	public String getWebsiteUrl() {
		return websiteUrl;
	}

	public String getLogoUrl() {
		return logoUrl;
	}

	public String getLinkedinUrl() {
		return linkedinUrl;
	}

	public Short getFoundedYear() {
		return foundedYear;
	}

	public Country getCountry() {
		return country;
	}

	public City getCity() {
		return city;
	}

	public Set<Sector> getSectors() {
		return sectors;
	}

}
