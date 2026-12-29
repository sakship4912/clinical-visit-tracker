/**
 * Reads a patient's visits from the visit service for the visitList screen.
 * The address and login are in the Named Credential "Visit_Service", never in code.
 */
public with sharing class VisitController {
    public class Visit {
        @AuraEnabled public Long id;
        @AuraEnabled public String startsAt;
        @AuraEnabled public String reason;
        @AuraEnabled public String status;
    }

    @AuraEnabled
    public static List<Visit> getVisits(Long patientId) {
        if (patientId == null) {
            throw error('Enter a patient number.');
        }
        HttpRequest request = new HttpRequest();
        request.setEndpoint('callout:Visit_Service/api/patients/' + patientId + '/visits');
        request.setMethod('GET');
        request.setTimeout(10000);

        HttpResponse response;
        try {
            response = new Http().send(request);
        } catch (CalloutException e) {
            throw error('The visit service could not be reached.');
        }
        if (response.getStatusCode() != 200) {
            throw error('The visit service returned an error (' + response.getStatusCode() + ').');
        }
        return (List<Visit>) JSON.deserialize(response.getBody(), List<Visit>.class);
    }

    private static AuraHandledException error(String message) {
        AuraHandledException e = new AuraHandledException(message);
        e.setMessage(message); // without this, tests see only "Script-thrown exception"
        return e;
    }
}
