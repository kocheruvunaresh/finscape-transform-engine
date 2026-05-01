
package com.finscape.configurator.auth;

import java.util.Collections;
import java.util.Optional;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.finscape.commonlib.model.LoginUserEntity;
import com.finscape.commonlib.repository.LoginUserRepository;


public class DefaultAuthenticationProvider implements AuthenticationProvider
{

    private final LoginUserRepository loginUserRepository;

    public DefaultAuthenticationProvider( LoginUserRepository loginUserRepository )
    {
        this.loginUserRepository = loginUserRepository;
    }

    @Override
    public boolean supports( final Class< ? > authentication )
    {
        return authentication.equals( UsernamePasswordAuthenticationToken.class );
    }

	@Override
	public Authentication authenticate(
			org.springframework.security.core.Authentication authentication) throws AuthenticationException {
		if ( authentication.getName() == null || authentication.getCredentials() == null )
        {
            return null;
        }

        if ( authentication.getName().isEmpty() || authentication.getCredentials().toString().isEmpty() )
        {
            return null;
        }

        final Optional< LoginUserEntity > appUser = this.loginUserRepository.findById( authentication.getName() );

        if ( appUser.isPresent() )
        {
            final LoginUserEntity user = appUser.get();
            final String userName = authentication.getName();
            final Object providedUserPassword = authentication.getCredentials();

            if ( userName.equalsIgnoreCase( user.getUserName() )
                        && providedUserPassword.equals( user.getPassword() ) )
            {
                return new UsernamePasswordAuthenticationToken( user.getUserName(), user.getPassword(), Collections.singleton( new SimpleGrantedAuthority(user.getUserName()  ) ) );
            }
        }

        throw new UsernameNotFoundException( "Invalid username or password." );
	}
}
