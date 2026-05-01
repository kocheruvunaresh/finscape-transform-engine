<#-- @ftlvariable name="JsonUtil" type="de.consol.jbl.util.JsonUtil" -->
{
  "swagger": "2.0",
  "info": {
    "version": "1.0",
    "title": "API Manager Documentation",
    "contact": {}
  },
  "host": "${HOST_WITH_PORT}",
  "tags": [
    {
      "name": "api-manager-controller",
      "description": "API Manager Controller"
    }
  ],
  "paths": {
    "/${SERVICE_TYPE}": {
      "post": {
        "tags": [
          "api-manager-controller"
        ],
        "summary": "To execute the request",
        "operationId": "executeUsingPOST",
        "consumes": [
          "application/json"
        ],
        "produces": [
          "*/*"
        ],
        "parameters": [
          {
            "name": "Authorization",
            "in": "header",
            "description": "Authorization",
            "required": true,
            "type": "string"
          },
          {
            "in": "body",
            "name": "payload",
            "description": "payload",
            "required": true,
            "schema": {
              "$ref": "#/definitions/Payload"
            }
          },
          {
            "name": "SubscriptionKey",
            "in": "header",
            "description": "SubscriptionKey",
            "required": true,
            "type": "string"
          }
        ],
        "responses": {
          "200": {
            "description": "OK",
            "schema": {
              "$ref": "#/definitions/APIResponse"
            }
          },
          "201": {
            "description": "Created"
          },
          "401": {
            "description": "Unauthorized"
          },
          "403": {
            "description": "Forbidden"
          },
          "404": {
            "description": "Not Found"
          }
        }
      }
    }
  },
  "definitions": {
    "Payload": {
      "type": "object",
      "properties": {
        "content": {
          "type": "string",
          <#if REQUEST_JSON??>
			"example": ${REQUEST_JSON}
		  <#else>
			"example": ""
		  </#if>
        }
      },
      "title": "Payload"
    },
    "APIResponse": {
      "type": "object",
      "properties": {
        "content": {
          "type": "string",
          <#if RESPONSE_JSON??>
			"example": ${RESPONSE_JSON}
		  <#else>
			"example": ""
		  </#if>
        }
      },
      "title": "APIResponse"
    }
  }
}