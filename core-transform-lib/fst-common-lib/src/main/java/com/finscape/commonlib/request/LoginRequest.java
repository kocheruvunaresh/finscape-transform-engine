/*******************************************************************************
 * Copyright (c) 2021 Finscape Technologies.
 * All rights reserved. 
 * 
 * No part of this work may be reproduced, stored in a retrieval system, adopted
 * or transmitted in any form or by any means,electronic,mechanical,photographic,
 * graphic,optic recording or otherwise, translated in any language without the 
 * prior written permission of Finscape Technologies.
 * 
 *******************************************************************************/

package com.finscape.commonlib.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

/******************************************************************************/
/**
 * Data class for login request
 *
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class LoginRequest extends BaseReq{
	
	
	private static final long serialVersionUID = 1L;

	private Integer id;
	
	private String userName;

	private String password;

}
