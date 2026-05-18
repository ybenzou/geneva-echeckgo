/**
 * Three.js 3D Model Viewer - supports PLY and GLB
 * Exposes initModelViewer(canvas) and loadModel(url, type)
 */
import * as THREE from 'three';
import { PLYLoader } from './PLYLoader.js';
import { GLTFLoader } from './GLTFLoader.js';
import { OrbitControls } from './OrbitControls.js';

let scene, camera, renderer, controls, currentModel = null;
let rafId = null;
let resizeObserver = null;
let activeCanvas = null;

function disposeCurrentModel() {
  if (!currentModel) return;
  if (currentModel instanceof THREE.Group) {
    currentModel.traverse(obj => {
      if (obj.geometry) obj.geometry.dispose();
      if (obj.material) {
        if (Array.isArray(obj.material)) obj.material.forEach(m => m.dispose());
        else obj.material.dispose();
      }
    });
  } else {
    if (currentModel.geometry) currentModel.geometry.dispose();
    if (currentModel.material) {
      if (Array.isArray(currentModel.material)) currentModel.material.forEach(m => m.dispose());
      else currentModel.material.dispose();
    }
  }
  if (scene) scene.remove(currentModel);
  currentModel = null;
}

function initModelViewer(canvas) {
  if (!canvas) return;

  // Disconnect old ResizeObserver first
  if (resizeObserver) {
    resizeObserver.disconnect();
    resizeObserver = null;
  }

  // If renderer already exists on the same canvas, reuse it (avoid WebGL context churn)
  if (renderer && activeCanvas === canvas) {
    disposeCurrentModel();
    scene.clear();
    const ambient = new THREE.AmbientLight(0xffffff, 0.6);
    scene.add(ambient);
    const directional = new THREE.DirectionalLight(0xffffff, 0.8);
    directional.position.set(5, 5, 5);
    scene.add(directional);
    camera.position.set(0, 0, 5);
    controls.target.set(0, 0, 0);
    controls.update();
    _attachResizeObserver(canvas.parentElement);
    return;
  }

  // Full init: stop old animation loop and dispose old renderer
  if (rafId) { cancelAnimationFrame(rafId); rafId = null; }
  if (controls) { controls.dispose(); controls = null; }
  if (renderer) {
    renderer.dispose();
    renderer = null;
  }

  const container = canvas.parentElement;
  const width = container.clientWidth;
  const height = container.clientHeight;

  scene = new THREE.Scene();
  scene.background = new THREE.Color(0xf8fafc);

  camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 1000);
  camera.position.set(0, 0, 5);

  try {
    renderer = new THREE.WebGLRenderer({ canvas, antialias: true, failIfMajorPerformanceCaveat: false });
  } catch (err) {
    console.warn('WebGL init failed:', err);
    renderer = null;
  }
  if (!renderer) {
    scene = null;
    camera = null;
    activeCanvas = null;
    const ctx = canvas.getContext('2d');
    if (ctx) {
      ctx.font = '14px sans-serif';
      ctx.fillStyle = '#64748b';
      ctx.textAlign = 'center';
      ctx.fillText('3D 预览不可用，请检查浏览器硬件加速或刷新页面', width / 2, height / 2);
    }
    return;
  }

  activeCanvas = canvas;
  renderer.setSize(width, height);
  renderer.setPixelRatio(window.devicePixelRatio);
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1;

  const ambient = new THREE.AmbientLight(0xffffff, 0.6);
  scene.add(ambient);
  const directional = new THREE.DirectionalLight(0xffffff, 0.8);
  directional.position.set(5, 5, 5);
  scene.add(directional);

  controls = new OrbitControls(camera, canvas);
  controls.enableDamping = true;
  controls.dampingFactor = 0.08;
  controls.rotateSpeed = 0.8;
  controls.zoomSpeed = 1.2;
  controls.screenSpacePanning = true;

  _attachResizeObserver(container);

  function animate() {
    rafId = requestAnimationFrame(animate);
    if (controls) controls.update();
    if (renderer && scene && camera) renderer.render(scene, camera);
  }
  animate();
}

function _attachResizeObserver(container) {
  resizeObserver = new ResizeObserver(() => {
    if (!camera || !renderer) return;
    const w = container.clientWidth;
    const h = container.clientHeight;
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
    renderer.setSize(w, h);
  });
  resizeObserver.observe(container);
}

function disposeModelViewer() {
  if (resizeObserver) { resizeObserver.disconnect(); resizeObserver = null; }
  if (rafId) { cancelAnimationFrame(rafId); rafId = null; }
  disposeCurrentModel();
  if (controls) { controls.dispose(); controls = null; }
  if (renderer) { renderer.dispose(); renderer = null; }
  scene = null;
  camera = null;
  activeCanvas = null;
}

function loadModel(url, type) {
  if (!scene) return;
  disposeCurrentModel();

  if (type === 'ply') {
    const loader = new PLYLoader();
    loader.load(url, (geometry) => {
      geometry.computeBoundingSphere();
      const radius = geometry.boundingSphere.radius;
      geometry.center();
      const material = new THREE.PointsMaterial({
        size: Math.max(0.001, radius * 0.002),
        vertexColors: geometry.hasAttribute('color'),
        sizeAttenuation: true,
      });
      if (!geometry.hasAttribute('color')) {
        material.color = new THREE.Color(0x3b82f6);
      }
      const points = new THREE.Points(geometry, material);
      points.rotation.x = Math.PI;
      points.rotation.y = (120 * Math.PI) / 180;
      scene.add(points);
      currentModel = points;
      controls.target.set(0, 0, 0);
      controls.minDistance = radius * 0.3;
      controls.maxDistance = radius * 5;
      const dist = radius * 5;
      camera.position.set(-dist * 0.7, dist * 0.4, -dist * 0.7);
    }, undefined, (err) => console.error('PLY load error:', err));
  } else if (type === 'glb') {
    const loader = new GLTFLoader();
    loader.load(url, (gltf) => {
      const model = gltf.scene;
      const glbScale = 12;
      model.scale.setScalar(glbScale);
      const group = new THREE.Group();
      group.add(model);
      scene.add(group);
      group.updateMatrixWorld(true);
      const box = new THREE.Box3().setFromObject(group);
      const center = box.getCenter(new THREE.Vector3());
      const size = box.getSize(new THREE.Vector3());
      const maxDim = Math.max(size.x, size.y, size.z) || 1;
      group.position.sub(center);
      currentModel = group;
      controls.target.set(0, 0, 0);
      const scaledDim = maxDim * glbScale;
      controls.minDistance = scaledDim * 0.05;
      controls.maxDistance = scaledDim * 5;
      controls.zoomSpeed = 2.5;
      const dist = scaledDim * 5 / 12;
      const angle60 = (60 * Math.PI) / 180;
      camera.position.set(0, dist * 0.1, -dist * Math.cos(angle60));
    }, undefined, (err) => console.error('GLB load error:', err));
  }
}

window.initModelViewer = initModelViewer;
window.loadModel = loadModel;
window.disposeModelViewer = disposeModelViewer;
