package com.mortgage.pricing;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MortgageApplicationService {

    private final MortgageApplicationRepository repository;

    @Transactional(readOnly = true)
    public List<MortgageApplication> findAll() {
        return repository.findAll();
    }
}