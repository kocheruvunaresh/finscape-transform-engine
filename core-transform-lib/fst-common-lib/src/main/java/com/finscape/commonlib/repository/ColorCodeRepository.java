package com.finscape.commonlib.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.finscape.commonlib.model.ChartColors;

public interface ColorCodeRepository extends JpaRepository<ChartColors, Integer>{

}
