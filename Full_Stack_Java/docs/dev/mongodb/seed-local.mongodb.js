use('candidate-db');
db.Candidate.updateOne(
  { _id: 'cand-001' },
  {
    $set: {
      fullName: 'Asha Rao',
      email: 'asha.rao@example.com',
      summary: 'Full stack Java developer with Spring Boot experience.',
      skillDesc: 'Java, Spring Boot, MongoDB, Kafka, React',
      address: 'Hyderabad, India'
    }
  },
  { upsert: true }
);

use('job-db');
db.Job.updateOne(
  { _id: 'job-001' },
  {
    $set: {
      title: 'Java Full Stack Developer',
      description: 'Build Spring Boot microservices and React frontends.',
      position: 'Software Engineer',
      category: 'Engineering',
      skills: ['Java', 'Spring Boot', 'MongoDB', 'Kafka', 'React']
    }
  },
  { upsert: true }
);

use('recruiter-db');
db.Company.updateOne(
  { _id: 'comp-001' },
  { $set: { name: 'acme technologies', recruiters: [] } },
  { upsert: true }
);
db.Recruiter.updateOne(
  { _id: 'rec-001' },
  {
    $set: {
      name: 'Neha Sharma',
      email: 'neha.sharma@example.com',
      phone: '+91-9000000000',
      recruiterCompany: 'Acme Technologies',
      companies: [{ $ref: 'Company', $id: 'comp-001' }]
    }
  },
  { upsert: true }
);

use('application-db');
if (!db.Application.getIndexes().some((index) => index.key && index.key.resumeVersion === 1)) {
  db.Application.createIndex({ resumeVersion: 1 }, { unique: true });
}
db.Application.updateOne(
  { _id: 'app-001' },
  {
    $set: {
      resumeVersion: 1.01,
      candidateId: 'cand-001',
      jobId: 'job-001',
      date: ISODate('2026-06-09T00:00:00.000Z'),
      version: 0,
      status: false
    }
  },
  { upsert: true }
);
