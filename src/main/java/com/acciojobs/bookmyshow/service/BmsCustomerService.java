package com.acciojobs.bookmyshow.service;

import com.acciojobs.bookmyshow.entity.BmsAccount;
import com.acciojobs.bookmyshow.entity.BmsCustomer;
import com.acciojobs.bookmyshow.exception.BmsConflict;
import com.acciojobs.bookmyshow.exception.BmsMissing;
import com.acciojobs.bookmyshow.model.CustomerType;
import com.acciojobs.bookmyshow.repository.BmsAccountRepository;
import com.acciojobs.bookmyshow.repository.BmsCustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class BmsCustomerService {
    private final BmsCustomerRepository repository;
    private final BmsAccountRepository accountRepository;
    private final PasswordEncoder encoder;

    public CustomerType.View create(CustomerType.Input input){
        String email=input.email().strip().toLowerCase(Locale.ROOT);
        
        if(repository.existsByEmail(email)){
            throw new BmsConflict("email already Exist");
        }
        BmsCustomer cust=repository.save(new BmsCustomer(input.name().strip(),email));
        String hash=encoder.encode(input.password());
        accountRepository.save(new BmsAccount(cust.getId(), hash, false));

        return CustomerType.View.from(cust);

    }
    public CustomerType.View get(long id){
        return CustomerType.View.from(repository.findById(id).orElseThrow(()-> new BmsMissing("customer not found")));
    }
}
