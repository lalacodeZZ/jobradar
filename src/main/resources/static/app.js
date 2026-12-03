(function () {
  const QUESTIONS = {
    role: {
      prompt: 'Are you looking for an internship or a new-grad role?',
      colorClass: 'q-role',
      placeholder: 'type "internship" or "grad"',
    },
    cadence: {
      prompt: 'Would you like to sign-up for daily updates or weekly updates?',
      colorClass: 'q-cadence',
      placeholder: 'type "daily" or "weekly"',
    },
    name: {
      prompt: 'What is your first name?',
      colorClass: 'q-name',
      placeholder: 'enter first name',
    },
    email: {
      prompt: 'What is your email?',
      colorClass: 'q-email',
      placeholder: 'enter email',
    },
  };

  let allJobs = [];
  let step = 'role';
  let submitting = false;
  const draft = {
    roleFocus: '',
    cadence: '',
    firstName: '',
    email: '',
  };

  const terminalWindow = document.getElementById('terminal-window');
  const promptView = document.getElementById('prompt-view');
  const listView = document.getElementById('list-view');
  const lastUpdatedEl = document.getElementById('last-updated');
  const internshipCountEl = document.getElementById('internship-count');
  const fulltimeCountEl = document.getElementById('fulltime-count');
  const conversationEl = document.getElementById('conversation');
  const cliForm = document.getElementById('cli-form');
  const cliInput = document.getElementById('cli-input');
  const cliError = document.getElementById('cli-error');
  const cliStatus = document.getElementById('cli-status');
  const doneBlock = document.getElementById('done-block');
  const listTitleEl = document.getElementById('list-title');
  const jobsListEl = document.getElementById('jobs-list');

  function formatLocalIstTimestamp() {
    const now = new Date();
    const parts = new Intl.DateTimeFormat('en-US', {
      timeZone: 'Asia/Kolkata',
      weekday: 'short',
      month: 'short',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false,
    }).formatToParts(now);

    const get = (type) => (parts.find((p) => p.type === type) || {}).value || '';
    return (
      get('weekday') +
      ' ' +
      get('month') +
      ' ' +
      get('day') +
      ' ' +
      get('hour') +
      ':' +
      get('minute') +
      ':' +
      get('second') +
      ' IST'
    );
  }

  function setError(message) {
    if (!message) {
      cliError.hidden = true;
      cliError.textContent = '';
    } else {
      cliError.hidden = false;
      cliError.textContent = message;
    }
  }

  function renderConversation() {
    conversationEl.innerHTML = '';

    const stepsOrder = ['role', 'cadence', 'name', 'email'];
    const currentIdx = step === 'done' ? stepsOrder.length : stepsOrder.indexOf(step);

    for (let i = 0; i <= Math.min(currentIdx, stepsOrder.length - 1); i++) {
      const key = stepsOrder[i];
      const q = QUESTIONS[key];
      const block = document.createElement('div');

      const questionLine = document.createElement('div');
      questionLine.className = q.colorClass;
      questionLine.textContent = q.prompt;
      block.appendChild(questionLine);

      const answerValue =
        key === 'role'
          ? draft.roleFocus
          : key === 'cadence'
          ? draft.cadence
          : key === 'name'
          ? draft.firstName
          : draft.email;

      if (answerValue) {
        const answerLine = document.createElement('div');
        const prefix = document.createElement('span');
        prefix.textContent = 'user@jobradar.in ~ % ';
        answerLine.appendChild(prefix);
        answerLine.appendChild(document.createTextNode(answerValue));
        block.appendChild(answerLine);
      }

      conversationEl.appendChild(block);
    }

    if (step !== 'done') {
      cliInput.placeholder = QUESTIONS[step].placeholder;
      cliForm.hidden = false;
      doneBlock.hidden = true;
      cliInput.focus();
    } else {
      cliForm.hidden = true;
      doneBlock.hidden = false;
    }
  }

  function renderDoneState(data) {
    doneBlock.innerHTML = '';

    const doneTitle = document.createElement('div');
    doneTitle.className = 'done-title';
    doneTitle.textContent = 'Done!';
    doneBlock.appendChild(doneTitle);

    const msg = document.createElement('div');
    msg.textContent =
      "You'll receive updates of new India tech jobs " + draft.cadence + ' in your inbox :)';
    doneBlock.appendChild(msg);

    if (data.emailNote) {
      const note = document.createElement('div');
      note.className = 'small ' + (data.emailSent ? 'q-name' : 'muted');
      note.textContent = data.emailNote;
      doneBlock.appendChild(note);
    }

    const matched = Array.isArray(data.matchedJobs) ? data.matchedJobs : [];
    if (matched.length > 0) {
      const divider = document.createElement('div');
      divider.className = 'divider-block';

      const heading = document.createElement('div');
      heading.className = 'muted small';
      heading.textContent = 'Current matched India openings queued for ' + draft.email + ':';
      divider.appendChild(heading);

      const ul = document.createElement('ul');
      ul.className = 'matched-list';

      matched.forEach((job) => {
        const li = document.createElement('li');
        li.className = 'matched-item';

        const company = document.createElement('strong');
        company.textContent = job.company;
        li.appendChild(company);

        const title = document.createElement('span');
        title.textContent = '— ' + job.title;
        li.appendChild(title);

        const meta = document.createElement('span');
        meta.className = 'muted';
        meta.textContent = '(' + job.city + ' · ' + job.compensation + ')';
        li.appendChild(meta);

        const link = document.createElement('a');
        link.className = 'apply-link';
        link.href = job.applyUrl;
        link.target = '_blank';
        link.rel = 'noopener noreferrer';
        link.textContent = 'apply';
        li.appendChild(link);

        ul.appendChild(li);
      });

      divider.appendChild(ul);
      doneBlock.appendChild(divider);
    }

    const resetBtn = document.createElement('button');
    resetBtn.type = 'button';
    resetBtn.className = 'reset-link';
    resetBtn.textContent = 'sign up another email';
    resetBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      resetFlow();
    });
    doneBlock.appendChild(resetBtn);
  }

  function resetFlow() {
    step = 'role';
    draft.roleFocus = '';
    draft.cadence = '';
    draft.firstName = '';
    draft.email = '';
    cliInput.value = '';
    setError(null);
    doneBlock.innerHTML = '';
    renderConversation();
  }

  function showJobsList(mode) {
    promptView.hidden = true;
    listView.hidden = false;

    const filtered =
      mode === 'internships'
        ? allJobs.filter((j) => j.category === 'internship')
        : allJobs.filter((j) => j.category !== 'internship');

    listTitleEl.textContent =
      (mode === 'internships' ? 'India-Internships-2026' : 'India-Tech-Positions') +
      ' (' +
      filtered.length +
      ')';

    jobsListEl.innerHTML = '';
    filtered.forEach((job) => {
      const li = document.createElement('li');
      li.className = 'job-row';

      const info = document.createElement('div');
      const company = document.createElement('strong');
      company.textContent = job.company;
      info.appendChild(company);
      info.appendChild(document.createTextNode(' — ' + job.title));

      const sub = document.createElement('div');
      sub.className = 'muted';
      sub.textContent =
        job.city +
        ' · ' +
        job.workMode +
        ' · ' +
        job.compensation +
        ' · ' +
        (Array.isArray(job.skills) ? job.skills.join(', ') : '');
      info.appendChild(sub);

      const link = document.createElement('a');
      link.className = 'apply-link';
      link.href = job.applyUrl;
      link.target = '_blank';
      link.rel = 'noopener noreferrer';
      link.textContent = 'apply →';

      li.appendChild(info);
      li.appendChild(link);
      jobsListEl.appendChild(li);
    });
  }

  async function handleCommand(raw) {
    const trimmed = raw.trim();
    setError(null);

    if (trimmed.toLowerCase() === 'reset') {
      resetFlow();
      return;
    }

    if (step === 'role') {
      const lower = trimmed.toLowerCase();
      if (lower === 'internship' || lower === 'intern') {
        draft.roleFocus = 'internship';
        step = 'cadence';
        cliInput.value = '';
        renderConversation();
        return;
      }
      if (lower === 'grad' || lower === 'new-grad' || lower === 'new grad') {
        draft.roleFocus = 'grad';
        step = 'cadence';
        cliInput.value = '';
        renderConversation();
        return;
      }
      if (lower === 'experienced' || lower === 'exp' || lower === 'senior') {
        draft.roleFocus = 'experienced';
        step = 'cadence';
        cliInput.value = '';
        renderConversation();
        return;
      }
      setError('Please type "internship" or "grad"');
      return;
    }

    if (step === 'cadence') {
      const lower = trimmed.toLowerCase();
      if (lower !== 'daily' && lower !== 'weekly') {
        setError('Please type "daily" or "weekly"');
        return;
      }
      draft.cadence = lower;
      step = 'name';
      cliInput.value = '';
      renderConversation();
      return;
    }

    if (step === 'name') {
      if (!trimmed) {
        setError('Please enter your first name');
        return;
      }
      draft.firstName = trimmed;
      step = 'email';
      cliInput.value = '';
      renderConversation();
      return;
    }

    if (step === 'email') {
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      if (!emailRegex.test(trimmed)) {
        setError('Please enter a valid email');
        return;
      }

      draft.email = trimmed.toLowerCase();
      submitting = true;
      cliInput.disabled = true;
      cliStatus.hidden = false;

      try {
        const res = await fetch('/api/v1/alerts', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            firstName: draft.firstName,
            email: draft.email,
            roleFocus: draft.roleFocus || 'grad',
            cadence: draft.cadence || 'daily',
          }),
        });

        const text = await res.text();
        let data = {};
        try {
          data = JSON.parse(text);
        } catch {
          throw new Error('Server returned an unexpected response.');
        }

        if (!res.ok) {
          throw new Error(data.error || 'Could not save subscription.');
        }

        step = 'done';
        cliInput.value = '';
        renderConversation();
        renderDoneState(data);
      } catch (err) {
        draft.email = '';
        setError(err instanceof Error ? err.message : 'Unable to save subscription.');
      } finally {
        submitting = false;
        cliInput.disabled = false;
        cliStatus.hidden = true;
      }
    }
  }

  cliForm.addEventListener('submit', (e) => {
    e.preventDefault();
    if (!submitting) {
      void handleCommand(cliInput.value);
    }
  });

  cliInput.addEventListener('input', () => {
    if (!cliError.hidden) {
      setError(null);
    }
  });

  terminalWindow.addEventListener('click', () => {
    if (!promptView.hidden && step !== 'done') {
      cliInput.focus();
    }
  });

  document.getElementById('open-internships').addEventListener('click', (e) => {
    e.stopPropagation();
    showJobsList('internships');
  });

  document.getElementById('open-fulltime').addEventListener('click', (e) => {
    e.stopPropagation();
    showJobsList('fulltime');
  });

  document.getElementById('back-to-signup').addEventListener('click', () => {
    listView.hidden = true;
    promptView.hidden = false;
    if (step !== 'done') {
      cliInput.focus();
    }
  });

  // Initialize timestamp & fetch India jobs from Spring Boot API
  lastUpdatedEl.textContent = 'Last updated: ' + formatLocalIstTimestamp();
  renderConversation();

  fetch('/api/v1/jobs')
    .then((res) => (res.ok ? res.json() : null))
    .then((data) => {
      if (!data) return;
      if (Array.isArray(data.jobs)) {
        allJobs = data.jobs;
      }
      if (data.counts) {
        internshipCountEl.textContent = String(data.counts.internships || 0);
        fulltimeCountEl.textContent = String(data.counts.fullTime || 0);
      }
      if (data.lastUpdated) {
        lastUpdatedEl.textContent = 'Last updated: ' + data.lastUpdated;
      }
    })
    .catch(() => {
      // Keep client IST timestamp
    });
})();
