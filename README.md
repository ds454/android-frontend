# Android Frontend

Repo for the frontend of Locomotive, built for Android.

## Releasing a new build
There are two ways to publish a new app release.

#### Automatically
Jenkins listens for tag pushes to build and publish new releases on Github. To trigger a build release, run the following commands after pushing.
```shell
# Tag the most recent commit
git tag -a <version> -m <version>

# Push the tag
git push origin <version>
```

#### Manually
Releases can also be created by building `Dockerfile.release` with docker. It takes the following secret arguments.

| Secret Name | Variable | Description |
|---|---|---|
| Keystore | The key file placed in `keys/locomotive-release-apk.jks` | The key that signs the `.apk` file in the release. Contact Andrew to get it. |
| Keystore Password | Environment variable `KEYSTORE_PASSWORD` | The password protecting the keystore. |
| Key Password | Environment variable `KEY_PASSWORD` | The password protecting the key. |
| Github Release Token | Environment variable `GH_RELEASE_TOKEN` | A github token that has enough permissions to create a Github Release. |

It also takes the following build arguments.

| Argument Name | Variable | Description |
|---|---|---|
| Release Version | Environment variable `GH_RELEASE_VERSION` | The version of the app you are releasing, formatted as `v{major}.{minor}.{patch}`. |
| (Optional) Release Owner | Inside the build command, named `GH_RELEASE_OWNER` | The owner of the release, in the format `{owner}/{repository}`. Default `ds454/android-frontend`. |

After the key file has been downloaded to the right place and the environment variables have been set, run the following command to make a new app release on Github.

```shell
docker build -f Dockerfile.release --no-cache --secret id=keystore,src=keys/locomotive-release-apk.jks --secret id=keystore_password,env=KEYSTORE_PASSWORD --secret id=key_password,env=KEY_PASSWORD --secret id=gh_token,env=GH_RELEASE_TOKEN --build-arg GH_RELEASE_VERSION .
```

## Getting Started

Before doing anything, this repo needs to be cloned recursively. Make sure git can use your github username and token without prompts, and run the following command.
```
git clone --recurse-submodules https://github.com/ds454/android-frontend.git
```
This pulls the repository and the submodule `local-dev` which is needed to make sure everyone has the same versions of gRPC protos, the docker compose stack, and the Bruno project.

the git submodule is a reference to another repo inside a parent repo. In this situation, `android-frontend` is the parent repo, and `local-dev` is the submodule. By default submodules aren't pulled, so we need to specifically tell git to pull `local-dev` with the `--recurse-submodules` flag.

You have a couple different options for credentials.
- Enter username and token each time you open the container
- Store your credentials in git

If you want to do the second option, you will need to enter your username and token the first time the container is run. After that, it should cache your credentials so you won't need to enter them again. You should still save your token somewhere in case something weird happens.

#### Automatically updating `local-dev`
A way to automate updating the `local-dev` submodule needs to be implemented. Here is the command that needs to be run each time the project is opened.
```
git submodule update --remote --merge
```