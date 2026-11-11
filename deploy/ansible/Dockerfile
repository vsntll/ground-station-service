# Ansible controller for Windows hosts (Ansible doesn't run natively on Windows).
FROM python:3.12-slim
RUN apt-get update && apt-get install -y --no-install-recommends openssh-client && rm -rf /var/lib/apt/lists/* \
    && pip install --no-cache-dir "ansible-core>=2.17" boto3 botocore
COPY requirements.yml /tmp/requirements.yml
RUN ansible-galaxy collection install -r /tmp/requirements.yml
WORKDIR /work/deploy/ansible
# Explicit path: Windows bind mounts look world-writable, so Ansible would otherwise ignore ansible.cfg.
ENV ANSIBLE_CONFIG=/work/deploy/ansible/ansible.cfg
