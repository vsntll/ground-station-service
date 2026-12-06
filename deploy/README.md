# Deploying to AWS (k3s + Rancher)

`provision.yml` creates one EC2 instance; `site.yml` installs k3s, Rancher and the
full stack on it; `teardown.yml` deletes everything.

## Cost

New AWS accounts get $100 in credits on the 6-month Free plan. `m7i-flex.large`
is free-tier eligible and costs about $0.096/hour on demand: roughly 1,000
running hours, or about 6 weeks left on 24/7.

- **Before launching anything**, create a $25 AWS Budget alert (Billing → Budgets).
- Run the instance only while building or demoing. Use `teardown.yml` when done.
  A stopped instance still bills a little for its EBS volume.

## One-time setup

1. Give the controller AWS credentials with EC2 permissions: `aws configure`
   (IAM user keys in `~/.aws/credentials`), or `aws login` and pass short-lived
   keys into the container with
   `aws configure export-credentials --format env-no-export > aws.env` and
   `docker run --env-file aws.env ...` (delete `aws.env` afterwards).
2. In the EC2 console, create a key pair named `ground-station` in `us-east-1`
   and save it as `~/.ssh/ground-station.pem` with LF line endings (a CRLF key
   fails with `error in libcrypto`). To use another region, pass
   `-e aws_region=us-east-2` to every playbook or change
   `group_vars/all/vars.yml`.
3. Create the vault:
   ```sh
   cp group_vars/all/vault.example.yml group_vars/all/vault.yml
   # edit it, then:
   ansible-vault encrypt group_vars/all/vault.yml
   ```
   `vault.yml` is git-ignored even when encrypted.

## Running it

Ansible doesn't run natively on Windows, so use the controller image (or WSL):

```sh
cd deploy/ansible
docker build -t gs-ansible .
docker run --rm -it \
  -v "$(cd ../.. && pwd):/work" \
  -v "$HOME/.aws:/root/.aws:ro" \
  -v "$HOME/.ssh:/root/.ssh:ro" \
  gs-ansible bash

# inside the container:
ansible-playbook provision.yml
ansible-playbook site.yml --ask-vault-pass
ansible-playbook site.yml --ask-vault-pass   # second run should report changed=0
ansible-playbook teardown.yml
```

`site.yml` takes about 5 minutes on a fresh instance and prints the API,
Swagger and Rancher URLs at the end. The API can return `[]` for the first
minute or two while Rancher is still starting and the bridge waits to connect to
Renode. The second run reports `changed=0`. Rancher uses
`rancher.<public-ip>.sslip.io` with a self-signed certificate; sign in as
`admin` with the bootstrap password from the vault.

![Rancher showing the four ground-station workloads Active](img/rancher-workloads.png)

## kubectl access

Port 6443 isn't open to the internet. `site.yml` fetches
`kubeconfig-ground-station.yaml` next to the playbooks; tunnel to use it:

```sh
ssh -i ~/.ssh/ground-station.pem -L 6443:localhost:6443 ubuntu@<public-ip>
KUBECONFIG=deploy/ansible/kubeconfig-ground-station.yaml kubectl -n ground-station get pods
```

## Known limitations

- The Renode image on ghcr.io bakes in the demo HMAC key. To use a real key,
  rebuild it with `--build-arg HMAC_KEY=...`, push it, and put the same value in
  the vault.
- The security group allows only the IP you provisioned from. If your IP changes,
  re-run `provision.yml` to update it.
