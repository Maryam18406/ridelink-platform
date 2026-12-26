// Describes each management page: its table columns and its form fields.
// records.js reads this and does the actual work.

const PHONE = { pattern: /^\+?[0-9]{7,20}$/, hint: 'Use 7 to 20 digits, with an optional + at the start.' };
const EMAIL = { pattern: /^[^\s@]+@[^\s@]+\.[^\s@]+$/, hint: 'Enter a valid email address.' };

const tripLabel = trip => `#${trip.tripId} ${trip.pickupLocation} to ${trip.destination} (${fullName(trip.rider)})`;

const MODULES = {
    riders: {
        single: 'rider',
        id: 'riderId',
        inUse: 'This rider has trips on record, so it cannot be deleted.',
        duplicate: 'Another rider already uses this phone number or email.',
        columns: [
            ['Name', r => fullName(r)],
            ['Phone', r => r.phoneNo],
            ['Email', r => r.email]
        ],
        fields: [
            { name: 'firstName', label: 'First name', required: true, max: 50 },
            { name: 'lastName', label: 'Last name', required: true, max: 50 },
            { name: 'phoneNo', label: 'Phone number', type: 'tel', required: true, max: 20, ...PHONE },
            { name: 'email', label: 'Email', type: 'email', required: true, max: 100, ...EMAIL }
        ]
    },

    drivers: {
        single: 'driver',
        id: 'driverId',
        inUse: 'This driver has a vehicle or trips on record, so it cannot be deleted.',
        duplicate: 'Another driver already uses this phone number, email, or license number.',
        columns: [
            ['Name', d => fullName(d)],
            ['Phone', d => d.phoneNo],
            ['Email', d => d.email],
            ['License', d => d.licenseNo],
            ['Availability', d => d.availability]
        ],
        fields: [
            { name: 'firstName', label: 'First name', required: true, max: 50 },
            { name: 'lastName', label: 'Last name', required: true, max: 50 },
            { name: 'phoneNo', label: 'Phone number', type: 'tel', required: true, max: 20, ...PHONE },
            { name: 'email', label: 'Email', type: 'email', required: true, max: 100, ...EMAIL },
            { name: 'licenseNo', label: 'License number', required: true, max: 50 },
            { name: 'availability', label: 'Availability', required: true, options: ['Online', 'Offline'] }
        ]
    },

    vehicles: {
        single: 'vehicle',
        id: 'vehicleId',
        inUse: 'This vehicle is linked to other records, so it cannot be deleted.',
        duplicate: 'This plate number is already used, or the driver already has a vehicle.',
        columns: [
            ['Plate', v => v.plateNo],
            ['Model', v => v.model],
            ['Color', v => v.color],
            ['Type', v => v.vehicleType],
            ['Driver', v => fullName(v.driver)]
        ],
        fields: [
            // A driver can have only one vehicle, so drivers who already have one are hidden.
            { name: 'driver', label: 'Driver', required: true, onePerRecord: true,
              lookup: { path: '/api/drivers', id: 'driverId', label: fullName } },
            { name: 'plateNo', label: 'Plate number', required: true, max: 20 },
            { name: 'model', label: 'Model', required: true, max: 50 },
            { name: 'color', label: 'Color', max: 30 },
            { name: 'vehicleType', label: 'Vehicle type', required: true, max: 30, value: 'Car' }
        ]
    },

    trips: {
        single: 'trip',
        id: 'tripId',
        inUse: 'This trip has a payment or rating on record, so it cannot be deleted.',
        duplicate: 'This trip conflicts with an existing record.',
        columns: [
            ['Date', t => formatDate(t.tripDate)],
            ['Rider', t => fullName(t.rider)],
            ['Driver', t => fullName(t.driver)],
            ['Pickup', t => t.pickupLocation],
            ['Destination', t => t.destination],
            ['Type', t => t.tripType],
            ['Fare (EGP)', t => formatMoney(t.fare)],
            ['Status', t => t.tripStatus]
        ],
        fields: [
            { name: 'rider', label: 'Rider', required: true,
              lookup: { path: '/api/riders', id: 'riderId', label: fullName } },
            { name: 'driver', label: 'Driver', empty: 'Unassigned',
              lookup: { path: '/api/drivers', id: 'driverId', label: d => `${fullName(d)} (${d.availability})` } },
            { name: 'pickupLocation', label: 'Pickup location', required: true, max: 255 },
            { name: 'destination', label: 'Destination', required: true, max: 255 },
            { name: 'tripDate', label: 'Date and time', type: 'datetime-local', required: true },
            { name: 'tripType', label: 'Type', required: true, options: ['Ride', 'Delivery'] },
            { name: 'fare', label: 'Fare (EGP)', type: 'number', required: true },
            { name: 'tripStatus', label: 'Status', required: true,
              options: ['Pending', 'Accepted', 'Ongoing', 'Completed', 'Cancelled'] }
        ]
    },

    payments: {
        single: 'payment',
        id: 'paymentId',
        inUse: 'This payment is linked to other records, so it cannot be deleted.',
        duplicate: 'This trip already has a payment.',
        columns: [
            ['Trip', p => tripLabel(p.trip)],
            ['Amount (EGP)', p => formatMoney(p.amount)],
            ['Method', p => p.method],
            ['Date', p => formatDate(p.paymentDate)],
            ['Status', p => p.paymentStatus]
        ],
        fields: [
            // Choosing a trip copies its fare into the amount.
            { name: 'trip', label: 'Trip', required: true, onePerRecord: true,
              lookup: { path: '/api/trips', id: 'tripId', label: tripLabel }, copy: { from: 'fare', to: 'amount' } },
            { name: 'amount', label: 'Amount (EGP)', type: 'number', required: true },
            { name: 'method', label: 'Method', required: true, options: ['Cash', 'Card'] },
            { name: 'paymentDate', label: 'Date and time', type: 'datetime-local' },
            { name: 'paymentStatus', label: 'Status', required: true, options: ['Paid', 'Pending', 'Refunded'] }
        ]
    },

    ratings: {
        single: 'rating',
        id: 'ratingId',
        inUse: 'This rating is linked to other records, so it cannot be deleted.',
        duplicate: 'This trip already has a rating.',
        columns: [
            ['Trip', r => tripLabel(r.trip)],
            ['Driver', r => fullName(r.trip.driver)],
            ['Score', r => `${r.score} / 5`],
            ['Comment', r => r.comment],
            ['Date', r => formatDay(r.ratingDate)]
        ],
        fields: [
            // Only completed trips can be rated.
            { name: 'trip', label: 'Completed trip', required: true, onePerRecord: true,
              lookup: { path: '/api/trips', id: 'tripId', label: tripLabel, only: t => t.tripStatus === 'Completed' } },
            { name: 'score', label: 'Score', required: true, options: ['5', '4', '3', '2', '1'], number: true },
            { name: 'comment', label: 'Comment', type: 'textarea', max: 500 },
            { name: 'ratingDate', label: 'Date', type: 'date', required: true }
        ]
    }
};
