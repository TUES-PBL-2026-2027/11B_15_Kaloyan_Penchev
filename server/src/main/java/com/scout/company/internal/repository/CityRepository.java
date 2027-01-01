package com.scout.company.internal.repository;

import java.util.List;
import java.util.UUID;

import com.scout.company.internal.entity.City;
import org.springframework.data.repository.Repository;

public interface CityRepository extends Repository<City, UUID> {

	List<City> findAll();

	City save(City city);

}
