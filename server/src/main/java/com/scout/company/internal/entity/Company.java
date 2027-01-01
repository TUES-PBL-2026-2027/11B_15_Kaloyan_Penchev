package com.scout.company.internal.entity;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.scout.company.api.Country;
import com.scout.company.api.ImportedCompany;
import com.scout.company.api.Sector;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "companies")
public class Company {

	@Id
	@GeneratedValue
	private UUID id;

	private String wikidataId;

	private String domain;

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

	@ElementCollection
	@CollectionTable(name = "company_sectors", joinColumns = @JoinColumn(name = "company_id"))
	@Column(name = "sector")
	@Enumerated(EnumType.STRING)
	@BatchSize(size = 100)
	private Set<Sector> sectors = new HashSet<>();

	@Column(name = "is_hidden", updatable = false)
	private boolean hidden;

	@Column(name = "is_locked", updatable = false)
	private boolean locked;

	@CreationTimestamp
	private Instant createdAt;

	@UpdateTimestamp
	private Instant updatedAt;

	protected Company() {
	}

	public Company(ImportedCompany imported, City city) {
		this.wikidataId = imported.wikidataId();
		update(imported, city);
	}

	public void update(ImportedCompany imported, City city) {
		this.domain = imported.domain();
		this.name = imported.name();
		this.shortDescription = imported.shortDescription();
		this.websiteUrl = imported.websiteUrl();
		this.logoUrl = imported.logoUrl();
		this.linkedinUrl = imported.linkedinUrl();
		this.foundedYear = imported.foundedYear();
		this.country = imported.country();
		this.city = city;
		if (!sectors.equals(imported.sectors())) {
			sectors.clear();
			sectors.addAll(imported.sectors());
		}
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

	public boolean isLocked() {
		return locked;
	}

}
