import { createElement } from 'lwc';
import VisitList from 'c/visitList';
import getVisits from '@salesforce/apex/VisitController.getVisits';

jest.mock('@salesforce/apex/VisitController.getVisits', () => ({ default: jest.fn() }), { virtual: true });

const settle = () => new Promise((resolve) => setTimeout(resolve, 0));

async function show(patientId) {
    const element = createElement('c-visit-list', { is: VisitList });
    document.body.appendChild(element);
    const input = element.shadowRoot.querySelector('lightning-input');
    input.value = patientId;
    input.dispatchEvent(new CustomEvent('change'));
    element.shadowRoot.querySelector('lightning-button').click();
    await settle();
    return element.shadowRoot;
}

describe('c-visit-list', () => {
    afterEach(() => {
        document.body.replaceChildren();
        jest.clearAllMocks();
    });

    it('shows the visits of the chosen patient', async () => {
        getVisits.mockResolvedValue([{ id: 5, startsAt: '2027-02-01T10:00:00', reason: 'Follow-up', status: 'SCHEDULED' }]);
        const root = await show('1');
        expect(getVisits).toHaveBeenCalledWith({ patientId: '1' });
        const rows = root.querySelector('lightning-datatable').data;
        expect(rows).toHaveLength(1);
        expect(rows[0].startsAt).toBe('2027-02-01 10:00:00');
    });

    it('says when there are no visits', async () => {
        getVisits.mockResolvedValue([]);
        const root = await show('2');
        expect(root.textContent).toContain('This patient has no visits.');
        expect(root.querySelector('lightning-datatable')).toBeNull();
    });

    it('shows the error from Apex', async () => {
        getVisits.mockRejectedValue({ body: { message: 'The visit service could not be reached.' } });
        const root = await show('1');
        expect(root.querySelector('[role="alert"]').textContent).toBe('The visit service could not be reached.');
    });
});
