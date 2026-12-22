import { useDetailFormReducer } from '../../hooks/useDetailFormReducer';

// An STR has no sections whose rows are edited in the form itself: each of its lists is a sub-resource of its own
// (useSequenceTargetingReagentSubResources).
const ENTITY_TYPES = {};

/**
 * STR detail page form state and its dispatch. The STR's own fields are held here and saved with the STR.
 *
 * @returns {{strState: Object, strDispatch: Function}}
 */
export const useSequenceTargetingReagentReducer = () => {
	const [strState, strDispatch] = useDetailFormReducer('sequenceTargetingReagent', ENTITY_TYPES);
	return { strState, strDispatch };
};
