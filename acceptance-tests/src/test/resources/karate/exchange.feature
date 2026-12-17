Feature: Currency exchange - functional contracts and audit

Background:
  * url experienceUrl
  * def login = { username: '#(username)', password: '#(password)' }
  Given path 'auth', 'token'
  And request login
  When method post
  Then status 200
  And match response == { accessToken: '#string', tokenType: 'Bearer', expiresIn: '#number' }
  * def token = response.accessToken
  * def auth = 'Bearer ' + token
  * configure headers = { Authorization: '#(auth)' }

@success
Scenario: Create, search and update rate, convert and retain original audit
  Given path 'api/v1/exchange-rates'
  And request { sourceCurrency: 'USD', targetCurrency: 'PEN', rate: 3.75 }
  When method post
  Then status 201
  And match response contains { rate: 3.75, updatedBy: '#(username)', updatedAt: '#string' }
  Given path 'api/v1/exchange-rates/USD/PEN'
  When method get
  Then status 200
  And match response.rate == 3.75
  Given path 'api/v1/conversions'
  And request { userId: 1, amount: 100, sourceCurrency: 'USD', targetCurrency: 'PEN' }
  When method post
  Then status 201
  And match response contains { id: '#uuid', userId: 1, userName: 'Usuario de prueba', requestedBy: '#(username)', amount: 100, convertedAmount: 375, exchangeRate: 3.75, sourceCurrency: 'USD', targetCurrency: 'PEN', createdAt: '#string', code: 'CONVERSION_SUCCESS', message: 'Conversión realizada correctamente.' }
  * def originalId = response.id
  Given path 'api/v1/exchange-rates/USD/PEN'
  And request { rate: 4 }
  When method put
  Then status 200
  And match response contains { rate: 4, updatedBy: '#(username)' }
  Given path 'api/v1/conversions', originalId
  When method get
  Then status 200
  And match response contains { exchangeRate: 3.75, convertedAmount: 375, requestedBy: '#(username)' }
  Given path 'api/v1/conversions'
  And request { userId: 1, amount: 100, sourceCurrency: 'USD', targetCurrency: 'PEN' }
  When method post
  Then status 201
  And match response contains { convertedAmount: 400, exchangeRate: 4 }
  Given path 'api/v1/conversions', originalId
  * configure headers = {}
  And header Authorization = 'Bearer ' + otherActorToken
  When method get
  Then status 404
  And match response.code == 'CONVERSION_NOT_FOUND'

@success
Scenario: Round using the destination currency precision
  Given path 'api/v1/exchange-rates'
  And request { sourceCurrency: 'EUR', targetCurrency: 'JPY', rate: 100.5 }
  When method post
  Then status 201
  Given path 'api/v1/conversions'
  And request { userId: 1, amount: 1.50, sourceCurrency: 'EUR', targetCurrency: 'JPY' }
  When method post
  Then status 201
  And match response.convertedAmount == 151

@error
Scenario: Reject duplicate rate
  Given path 'api/v1/exchange-rates'
  And request { sourceCurrency: 'GBP', targetCurrency: 'USD', rate: 1.25 }
  When method post
  Then status 201
  Given path 'api/v1/exchange-rates'
  And request { sourceCurrency: 'GBP', targetCurrency: 'USD', rate: 1.26 }
  When method post
  Then status 409
  And match response == { code: 'RATE_EXISTS', message: 'El tipo de cambio ya existe.' }

@error
Scenario: Reject conversion without configured rate
  Given path 'api/v1/conversions'
  And request { userId: 1, amount: 10, sourceCurrency: 'GBP', targetCurrency: 'CHF' }
  When method post
  Then status 404
  And match response.code == 'RATE_NOT_FOUND'

@error
Scenario: Missing rate search
  Given path 'api/v1/exchange-rates/GBP/CHF'
  When method get
  Then status 404
  And match response.code == 'RATE_NOT_FOUND'

@error
Scenario: Missing rate update
  Given path 'api/v1/exchange-rates/GBP/CHF'
  And request { rate: 1.2 }
  When method put
  Then status 404
  And match response.code == 'RATE_NOT_FOUND'

@error
Scenario Outline: Reject invalid conversion input
  Given path 'api/v1/conversions'
  And request { userId: <user>, amount: <amount>, sourceCurrency: '<source>', targetCurrency: '<target>' }
  When method post
  Then status 400
  And match response contains { code: '<code>', message: '#string' }
  Examples:
    | user | amount  | source | target | code             |
    | 0    | 10      | USD    | PEN    | INVALID_REQUEST  |
    | 1    | 0       | USD    | PEN    | INVALID_REQUEST  |
    | 1    | -1      | USD    | PEN    | INVALID_REQUEST  |
    | 1    | 10      | usd    | PEN    | INVALID_REQUEST  |
    | 1    | 10      | ZZZ    | PEN    | INVALID_CURRENCY |
    | 1    | 10      | USD    | USD    | INVALID_PAIR     |
    | 1    | 0.00001 | USD    | PEN    | INVALID_REQUEST  |

@error
Scenario: Reject excess origin precision after finding an existing rate
  Given path 'api/v1/exchange-rates'
  And request { sourceCurrency: 'CAD', targetCurrency: 'EUR', rate: 0.7 }
  When method post
  Then status 201
  Given path 'api/v1/conversions'
  And request { userId: 1, amount: 1.001, sourceCurrency: 'CAD', targetCurrency: 'EUR' }
  When method post
  Then status 400
  And match response.code == 'INVALID_AMOUNT'

@error
Scenario Outline: Reject invalid rate registration
  Given path 'api/v1/exchange-rates'
  And request { sourceCurrency: '<source>', targetCurrency: '<target>', rate: <rate> }
  When method post
  Then status 400
  And match response contains { code: '<code>', message: '#string' }
  Examples:
    | source | target | rate | code             |
    | USD    | PEN    | 0    | INVALID_REQUEST  |
    | USD    | PEN    | -1   | INVALID_REQUEST  |
    | USD    | USD    | 1    | INVALID_PAIR     |
    | USD    | ZZZ    | 1    | INVALID_CURRENCY |

@error
Scenario Outline: Translate external provider failures into functional errors
  Given path 'api/v1/conversions'
  And request { userId: <user>, amount: 10, sourceCurrency: 'USD', targetCurrency: 'PEN' }
  When method post
  Then status <status>
  And match response contains { code: '<code>', message: '#string' }
  Examples:
    | user | status | code                    |
    | 2    | 404    | USER_NOT_FOUND          |
    | 3    | 502    | GOREST_ERROR            |
    | 4    | 504    | GOREST_TIMEOUT          |
    | 5    | 502    | GOREST_INVALID_RESPONSE |
    | 6    | 502    | GOREST_INVALID_RESPONSE |

@security
Scenario: Reject absent bearer token
  * configure headers = {}
  Given path 'api/v1/exchange-rates/USD/PEN'
  When method get
  Then status 401

@security
Scenario: Reject malformed bearer token
  Given path 'api/v1/exchange-rates/USD/PEN'
  * configure headers = {}
  And header Authorization = 'Bearer invalid'
  When method get
  Then status 401

@security
Scenario: Reject correctly signed token for wrong audience
  Given path 'api/v1/exchange-rates/USD/PEN'
  * configure headers = {}
  And header Authorization = 'Bearer ' + wrongAudienceToken
  When method get
  Then status 401

@security
Scenario: Public JWT cannot authenticate directly to support
  Given url supportUrl
  And path 'internal/v1/exchange-rates/USD/PEN'
  When method get
  Then status 401

@security
Scenario: Reject incorrect credentials with functional message
  Given path 'auth/token'
  And request { username: '#(username)', password: 'wrong-password-example' }
  When method post
  Then status 401
  And match response == { code: 'INVALID_CREDENTIALS', message: 'Credenciales inválidas.' }

@error
Scenario: Reject absent body fields
  Given path 'api/v1/conversions'
  And request { userId: 1 }
  When method post
  Then status 400
  And match response.code == 'INVALID_REQUEST'

@error
Scenario: Reject missing conversion
  * def UUID = Java.type('java.util.UUID')
  * def id = UUID.randomUUID().toString()
  Given path 'api/v1/conversions', id
  When method get
  Then status 404
  And match response.code == 'CONVERSION_NOT_FOUND'
