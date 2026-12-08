FROM msd-docker-virtual.bin.swisscom.com/sd-sp/sd-sp:5.4.1

COPY target/cpq-*.zip /cloud/solutions/cpq.zip
COPY docker/sd/deploy-cpq.sh /cloud/scripts/setup/10_deploy_cpq.sh
RUN dnf install -y openssh-server openssh-clients xauth mlocate

#Set root password
RUN echo 'secret' | passwd --stdin root

#Configure sshd
RUN echo -e '\nPermitRootLogin yes\n' >> /etc/ssh/sshd_config
RUN ssh-keygen -t rsa -f /etc/ssh/ssh_host_rsa_key
RUN ssh-keygen -t dsa -f /etc/ssh/ssh_host_dsa_key
RUN ssh-keygen -t ecdsa -f /etc/ssh/ssh_host_ecdsa_key
RUN ssh-keygen -t ed25519 -f /etc/ssh/ssh_host_ed25519_key -N ''

#Add scripts to be executed during docker setup phase
ADD docker/sd/init-ssh.sh /cloud/scripts/setup/

#Configure LICENSEFILE
ADD docker/sd/license.dat /opt/OV/ServiceActivator/license.dat
