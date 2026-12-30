.PHONY: verify verify-infra verify-commerce-config verify-mobile verify-release verify-store site site-publish verify-ios-contract verify-ios-macos build-ios-device archive-ios verify-all bench bench-apk release-apk release-aab audit up down test test-integration vet fmt-check cover secrets

verify: vet fmt-check test

verify-infra:
	python3 -m unittest discover -s infra/test -p '*_test.py'
	python3 infra/test/run.py
	python3 infra/test/verify_lifecycle.py

verify-commerce-config:
	python3 infra/verify_commerce_config.py
	python3 infra/verify_account_mail_config.py

verify-mobile: verify-ios-contract
	cd app && ./gradlew :shared:jvmTest :composeApp:testDebugUnitTest :composeApp:compileTestKotlinIosSimulatorArm64 :composeApp:compileKotlinIosArm64 :composeApp:assembleDebug

# What the store build needs to pass: R8, lint and unit tests. Needs no key; with
# one configured, ARGS must carry what a signed bundle needs.
verify-release:
	cd app && ./gradlew :composeApp:lintRelease :composeApp:testReleaseUnitTest :composeApp:bundleRelease $(ARGS)

# Limits and forbidden claims of the Play listing texts, and the public pages.
verify-store:
	python3 store/verify_listing.py
	python3 store/site/site_test.py

# Public pages: a draft to look at, or the folder to upload. Neither publishes.
site:
	python3 store/site/build.py

site-publish:
	python3 store/site/build.py --publish

# Signed when the HABIMETRIA_KEYSTORE_* and HABIMETRIA_KEY_* values are set,
# unsigned otherwise; the build prints which. See docs/05-mobile/toolchain.md.
# make release-apk ARGS="-Pvault.versionCode=5 -Pvault.versionName=1.0.1"
# A signed bundle also needs the policy address and the account.
release-apk:
	cd app && ./gradlew :composeApp:assembleRelease $(ARGS)
	ls -lh app/composeApp/build/outputs/apk/release/*.apk

release-aab:
	cd app && ./gradlew :composeApp:bundleRelease $(ARGS)
	ls -lh app/composeApp/build/outputs/bundle/release/*.aab

bench:
	cd app && ./gradlew :shared:jvmTest --tests "vault.local.PerfProbeTest"

bench-apk:
	cd app && ./gradlew :composeApp:assembleRelease
	ls -lh app/composeApp/build/outputs/apk/release/*.apk
	du -h app/composeApp/build/outputs/apk/release/*.apk

verify-ios-contract:
	python3 app/iosApp/check_contract.py

verify-ios-macos: verify-ios-contract
	app/iosApp/build_ios.sh simulator

build-ios-device: verify-ios-contract
	app/iosApp/build_ios.sh device

archive-ios: verify-ios-contract
	app/iosApp/build_ios.sh archive $(ARGS)

verify-all: verify verify-mobile

vet:
	cd backend && go vet ./...

# Some tests read files outside the Go module, which its cache does not notice.
test:
	cd backend && go test -count=1 ./...

test-integration:
	cd backend && go test -run Integration ./...

fmt-check:
	cd backend && test -z "$$(gofmt -l .)" || (gofmt -l . && exit 1)

cover:
	cd backend && ./check_coverage.sh

# Coarse high-confidence secret patterns and key files (no dependencies, runs
# anywhere, also in CI). It reads the current tree only, not the history.
secrets:
	test -z "$$(git ls-files '*.jks' '*.keystore' '*.p12' '*.pfx' '*keystore.properties')" || (echo "key file committed" && exit 1)
	! git grep -n -E "AKIA[0-9A-Z]{16}|sk_live_[A-Za-z0-9]+|ghp_[A-Za-z0-9]{20,}|-----BEGIN [A-Z ]*PRIVATE KEY-----" -- . ':!*.md' || (echo "possible secret committed" && exit 1)

# Audit pack for controladoria: one command exporting the evidence bundle
# (commit, gates, migrations, coverage, fixture verification) to a
# timestamped text file. Evidence only; legal conclusions stay counsel-owned.
audit:
	./audit_pack.sh

up:
	cp -n infra/.env.example infra/.env 2>/dev/null || true
	docker compose -f infra/docker-compose.yml up --build

down:
	docker compose -f infra/docker-compose.yml down
