{
  inputs.nixpkgs.url = "https://channels.nixos.org/nixos-unstable/nixexprs.tar.xz";

  outputs =
    { nixpkgs, ... }:
    let
      pkgs = nixpkgs.legacyPackages.x86_64-linux;
    in
    {
      devShells.x86_64-linux.default = pkgs.mkShell {
        packages = [
          pkgs.cmake
          pkgs.ninja
          pkgs.patchelfUnstable
        ];
        dontUseCmakeConfigure = true;
        CMAKE = "${pkgs.cmake}/bin/cmake";
        PATCHELF = "${pkgs.patchelfUnstable}/bin/patchelf";
        CMAKE_GENERATOR = "Ninja";
        LD_LIBRARY_PATH = pkgs.lib.makeLibraryPath [ pkgs.zlib ];
      };
    };
}
