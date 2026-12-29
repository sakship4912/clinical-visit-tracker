@IsTest
private class VisitControllerTest {
    private class MockVisitService implements HttpCalloutMock {
        private final Integer status;
        private final String body;

        MockVisitService(Integer status, String body) {
            this.status = status;
            this.body = body;
        }

        public HttpResponse respond(HttpRequest request) {
            Assert.isTrue(request.getEndpoint().endsWith('/api/patients/1/visits'), request.getEndpoint());
            HttpResponse response = new HttpResponse();
            response.setStatusCode(status);
            response.setBody(body);
            return response;
        }
    }

    @IsTest
    static void returnsVisits() {
        Test.setMock(HttpCalloutMock.class, new MockVisitService(200,
            '[{"id":5,"patientId":1,"startsAt":"2027-02-01T10:00:00","reason":"Follow-up","status":"SCHEDULED"}]'));
        Test.startTest();
        List<VisitController.Visit> visits = VisitController.getVisits(1L);
        Test.stopTest();
        Assert.areEqual(1, visits.size());
        Assert.areEqual('Follow-up', visits[0].reason);
        Assert.areEqual('SCHEDULED', visits[0].status);
    }

    @IsTest
    static void reportsAServiceError() {
        Test.setMock(HttpCalloutMock.class, new MockVisitService(500, ''));
        Test.startTest();
        try {
            VisitController.getVisits(1L);
            Assert.fail('Expected an error');
        } catch (AuraHandledException e) {
            Assert.isTrue(e.getMessage().contains('500'), e.getMessage());
        }
        Test.stopTest();
    }

    @IsTest
    static void needsAPatientNumber() {
        try {
            VisitController.getVisits(null);
            Assert.fail('Expected an error');
        } catch (AuraHandledException e) {
            Assert.isTrue(e.getMessage().contains('patient number'), e.getMessage());
        }
    }
}
