package com.finscape.configurator.service;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.finscape.commonlib.model.LoginUserEntity;

@Service
public class UserDetailsServiceImpl implements UserDetailsService
{
    @Autowired
    private LoginUserService userInfoDAO;

    @Override
    public UserDetails loadUserByUsername( String username ) throws UsernameNotFoundException
    {
        LoginUserEntity loginUserEntity = userInfoDAO.getUserInfoByUserName( username );
        if(loginUserEntity!=null) {
        	GrantedAuthority authority = new SimpleGrantedAuthority( loginUserEntity.getUserName() );
            return new User( loginUserEntity.getEmail(), loginUserEntity.getPassword(), Arrays.asList( authority ) );
        } else {
        	throw new UsernameNotFoundException("Could not find user with name :: "+username);
        }
    }
}