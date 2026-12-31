Name:           student-api
# - %%{?_version} expands to the value passed via `rpmbuild --define "_version X.Y.Z"`. If no value is passed, it expands to empty string.
# - %%{!?_version:0.0.1} acts as a fallback default if _version is not passed.
Version:        %{?_version}%{!?_version:0.0.1}
# - Same conditional pattern applies to _release (defaults to 1)
Release:        %{?_release}%{!?_release:1}%{?dist}
Summary:        Simple Java Student API service

License:        MIT
URL:            https://example.com/%{name}

BuildArch:      noarch

# RPM internally extracts the base filename from this URL below and expects it at local SOURCES directory. The URL tells other developers and automated tools exactly where the upstream source code was downloaded from. 
# We can only provide a filename also. In that case, those files inside the spec can be referenced as SOURCE0, SOURCE1 etc. 

Source0:        https://example.com/%{name}/release/%{name}-%{version}.tar.gz

# Use the name of the package e.g. java-21-openjdk, not the Name-Version-Release.Arch format e.g. python-2.7.5-34.el7.x86_64  
Requires:       java-21-openjdk

%description
A simple HTTP API service written in Java that exposes student endpoints.

%prep
# Instead of the following, we could also use %%autosetup
%setup -q

%build
# we have nothing to build.

%install

mkdir -p %{buildroot}%{_prefix}/lib/%{name}
mkdir -p %{buildroot}%{_unitdir}
mkdir -p %{buildroot}%{_sysconfdir}/%{name}

install -m 0755 run.sh %{buildroot}%{_prefix}/lib/%{name}/run.sh
install -m 0644 student-api.jar %{buildroot}%{_prefix}/lib/%{name}/student-api.jar
install -m 0644 student-api.service %{buildroot}%{_unitdir}
install -m 0644 student-api.conf %{buildroot}%{_sysconfdir}/%{name}/
install -m 0644 students.json %{buildroot}%{_sysconfdir}/%{name}/

%files

%dir %{_prefix}/lib/%{name}
%{_prefix}/lib/%{name}/student-api.jar
%{_prefix}/lib/%{name}/run.sh

%{_unitdir}/student-api.service

%dir %{_sysconfdir}/%{name}/
%config(noreplace) %{_sysconfdir}/%{name}/student-api.conf
%config(noreplace) %{_sysconfdir}/%{name}/students.json

%post
%systemd_post student-api.service

%preun
%systemd_preun student-api.service

%postun
%systemd_postun_with_restart student-api.service

%changelog
* Tue Mar 10 2026 Steve <steve@example.com> - 1.0-1
- Initial package