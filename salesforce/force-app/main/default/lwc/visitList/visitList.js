import { LightningElement } from 'lwc';
import getVisits from '@salesforce/apex/VisitController.getVisits';

export default class VisitList extends LightningElement {
    patientId;
    visits;
    error;
    isLoading = false;

    columns = [
        { label: 'Starts at', fieldName: 'startsAt' },
        { label: 'Reason', fieldName: 'reason' },
        { label: 'Status', fieldName: 'status' }
    ];

    get hasVisits() {
        return this.visits?.length > 0;
    }

    get isEmpty() {
        return this.visits?.length === 0;
    }

    handlePatientChange(event) {
        this.patientId = event.target.value;
    }

    async loadVisits() {
        this.isLoading = true;
        this.error = undefined;
        this.visits = undefined;
        try {
            const visits = await getVisits({ patientId: this.patientId });
            this.visits = visits.map((visit) => ({ ...visit, startsAt: visit.startsAt.replace('T', ' ') }));
        } catch (e) {
            this.error = e.body?.message ?? 'Something went wrong. Try again.';
        } finally {
            this.isLoading = false;
        }
    }
}
