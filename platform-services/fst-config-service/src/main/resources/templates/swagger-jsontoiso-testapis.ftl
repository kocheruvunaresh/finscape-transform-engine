<#-- @ftlvariable name="JsonUtil" type="de.consol.jbl.util.JsonUtil" -->
{
    "openapi": "3.0.1",
    "info": {
        "title": "API Manager JsonToISO APIs",
        "description": "API v1.0 <div><span class='servers-title'>oAuth URL&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;:&nbsp;&nbsp;&nbsp;</span><span class='servers-title'>${OAUTH_URL}</span></div>  <div><span class='servers-title'>Basic Auth URL&nbsp;: &nbsp; </span><span class='servers-title'>${BASIC_AUTH_URL}</span></div> <div><span class='servers-title'>No Auth URL&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;: &nbsp; </span><span class='servers-title'>${NOAUTH_URL}</span></div>",
        "version": "1.0"
    },
    "servers": [
        {
            "url": "${HOST_WITH_PORT}",
            "description": "Generated Server URL"
        }
    ],
    "paths": {
        "/iso/{serviceName}/{operationName}/{version}": {
            "post": {
                "tags": [
                    "api-manager-controller"
                ],
                "operationId": "executePost",
                "parameters": [
                    {
                        "name": "SubscriptionKey",
                        "in": "header",
                        "required": false,
                        "schema": {
                            "type": "string"
                        }
                    },
                    {
                        "name": "serviceName",
                        "in": "path",
                        "required": true,
                        "default": "${SERVICE_NAME}",
                        "schema": {
                            "type": "string"
                        }
                    },
                    {
                        "name": "operationName",
                        "in": "path",
                        "required": true,
                        "default": "${OPERATION_NAME}",
                        "schema": {
                            "type": "string"
                        }
                    },
                    {
                        "name": "version",
                        "in": "path",
                        "required": true,
                        "default": "${VERSION}",
                        "schema": {
                            "type": "string"
                        }
                    }
                ],
                "requestBody": {
                    "content": {
                        "application/json": {
                            "schema": {
                                "type": "string",
								<#if REQUEST_JSON??>
									"example": ${REQUEST_JSON}
								<#else>
									"example": ""
								</#if>
                            }
                        }
                    }
                },
                "responses": {
                    "200": {
                        "description": "OK",
                        "content": {
                            "*/*": {
                                "schema": {
                                    "type": "object"
                                }
                            }
                        }
                    }
                }
            }
        }
    }    
}