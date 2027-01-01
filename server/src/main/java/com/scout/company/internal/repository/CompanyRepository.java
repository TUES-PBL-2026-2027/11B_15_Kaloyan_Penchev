package com.scout.company.internal.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.scout.company.api.Country;
import com.scout.company.internal.dto.response.CityOnGlobeResponse;
import com.scout.company.internal.entity.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface CompanyRepository extends Repository<Company, UUID>, JpaSpecificationExecutor<Company> {

	List<Company> findAll();

	Company save(Company company);

	long count();

	boolean existsByIdAndHiddenFalse(UUID id);

	@Override
	@EntityGraph(attributePaths = "city")
	List<Company> findAll(Specification<Company> filter);

	@Override
	@EntityGraph(attributePaths = "city")
	Page<Company> findAll(Specification<Company> filter, Pageable pageable);

	@EntityGraph(attributePaths = "city")
	Optional<Company> findByIdAndHiddenFalse(UUID id);

	@Query("""
			select new com.scout.company.internal.dto.response.CityOnGlobeResponse(
				city.id, city.name, city.latitude, city.longitude, count(company))
			from Company company join company.city city
			where company.hidden = false
			group by city.id, city.name, city.latitude, city.longitude
			order by city.name, city.id""")
	List<CityOnGlobeResponse> findCitiesWithCompanies();

	@Query("select distinct company.country from Company company where company.hidden = false")
	List<Country> findCountriesWithCompanies();

}
