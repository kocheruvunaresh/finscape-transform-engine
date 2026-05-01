package com.finscape.jsontransformer.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finscape.commonlib.model.ServiceChannel;
import com.finscape.commonlib.repository.ServiceChannelRepository;

@Service
public class ServiceChannelService
{
    @Autowired
    private ServiceChannelRepository repository;
    
    public ServiceChannel findByClientId( String clientId ) 
    {
        return repository.findByClientId( clientId );
    }
    
    public ServiceChannel findByClientIdAndClientSecret( String clientId, String clientSecret )
    {
        return repository.findByClientIdAndClientSecret( clientId, clientSecret );
    }
}
